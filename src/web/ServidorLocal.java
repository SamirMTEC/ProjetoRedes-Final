package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dominio.AnaliseGrafo;
import dominio.AnaliseImpacto;
import dominio.DescobertaRede;
import dominio.Enlace;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Exibe a mesma simulação no navegador, somente neste computador. */
public class ServidorLocal {
    private final Rede rede;
    private final AnaliseGrafo analise;
    private final Map<String, Status> estadosAntesDaFalha = new HashMap<>();

    private ServidorLocal() {
        rede = new Rede("Rede Campus", Path.of("data", "historico-web.txt"));
        DescobertaRede descoberta = new DescobertaRede();
        descoberta.descobrirSimulado(rede);
        descoberta.descobrirEnlacesSimulados(rede);
        rede.definirReferencia("RTR-01");
        rede.buscarEquipamento("SV-03").setStatus(Status.DEGRADADO);
        analise = new AnaliseGrafo(rede);
    }

    public static void main(String[] args) throws IOException {
        int porta = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        if (porta < 1 || porta > 65535) throw new IllegalArgumentException("Porta inválida.");
        ServidorLocal aplicacao = new ServidorLocal();
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", porta), 0);
        servidor.createContext("/", aplicacao::atender);
        servidor.start();
        System.out.println("Abra http://localhost:" + porta);
    }

    private void atender(HttpExchange requisicao) throws IOException {
        try {
            String metodo = requisicao.getRequestMethod();
            String caminho = requisicao.getRequestURI().getPath();
            String origem = requisicao.getRequestHeaders().getFirst("Origin");
            String enderecoLocal = "http://localhost:" + requisicao.getLocalAddress().getPort();
            String enderecoNumerico = "http://127.0.0.1:" + requisicao.getLocalAddress().getPort();
            if ("POST".equals(metodo) && origem != null
                    && !origem.equals(enderecoLocal) && !origem.equals(enderecoNumerico)) {
                responder(requisicao, 403, "application/json", "{\"erro\":\"Origem não permitida\"}");
                return;
            }
            if ("GET".equals(metodo) && "/".equals(caminho)) {
                responder(requisicao, 200, "text/html", Files.readString(Path.of("web", "index.html")));
            } else if ("GET".equals(metodo) && "/api/estado".equals(caminho)) {
                responder(requisicao, 200, "application/json", estado());
            } else if ("POST".equals(metodo) && caminho.startsWith("/api/nos/")) {
                String id = caminho.substring("/api/nos/".length());
                Equipamento equipamento = rede.buscarEquipamento(id);
                if (equipamento == null) {
                    responder(requisicao, 404, "application/json", "{\"erro\":\"Nó desconhecido\"}");
                    return;
                }
                if (equipamento.getStatus() == Status.OFFLINE) {
                    rede.definirStatusEquipamento(id, estadosAntesDaFalha.getOrDefault(id, Status.ONLINE));
                    estadosAntesDaFalha.remove(id);
                } else {
                    estadosAntesDaFalha.put(id, equipamento.getStatus());
                    rede.definirStatusEquipamento(id, Status.OFFLINE);
                }
                responder(requisicao, 200, "application/json", estado());
            } else if ("POST".equals(metodo) && caminho.startsWith("/api/enlaces/")) {
                String[] extremos = caminho.substring("/api/enlaces/".length()).split("/", -1);
                Enlace enlace = extremos.length == 2
                        ? rede.buscarEnlace(extremos[0], extremos[1]) : null;
                if (enlace == null) {
                    responder(requisicao, 404, "application/json", "{\"erro\":\"Enlace desconhecido\"}");
                    return;
                }
                rede.definirEstadoEnlace(enlace.origem(), enlace.destino(), !enlace.ativo());
                responder(requisicao, 200, "application/json", estado());
            } else {
                responder(requisicao, 404, "text/plain", "Página não encontrada");
            }
        } catch (Exception erro) {
            erro.printStackTrace();
            responder(requisicao, 500, "application/json", "{\"erro\":\"Falha na simulação\"}");
        }
    }

    private static void responder(HttpExchange requisicao, int codigo, String tipo, String corpo)
            throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        requisicao.getResponseHeaders().set("Content-Type", tipo + "; charset=utf-8");
        requisicao.getResponseHeaders().set("Cache-Control", "no-store");
        requisicao.sendResponseHeaders(codigo, bytes.length);
        try (var saida = requisicao.getResponseBody()) {
            saida.write(bytes);
        }
    }

    private String estado() {
        List<Equipamento> equipamentos = rede.listarEquipamentos().stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId())).toList();
        List<Enlace> enlaces = rede.listarEnlaces();
        AnaliseImpacto impacto = rede.analisarImpacto();
        AnaliseGrafo.Caminho caminho = analise.menorCaminho("RTR-01", "AP-04");
        StringBuilder json = new StringBuilder("{");
        json.append("\"equipamentos\":[");
        for (int i = 0; i < equipamentos.size(); i++) {
            if (i > 0) json.append(',');
            Equipamento e = equipamentos.get(i);
            json.append("{\"id\":").append(aspas(e.getId()))
                    .append(",\"ip\":").append(aspas(e.getIp()))
                    .append(",\"tipo\":").append(aspas(e.getTipo().name()))
                    .append(",\"setor\":").append(aspas(e.getSetor()))
                    .append(",\"status\":").append(aspas(e.getStatus().name()))
                    .append('}');
        }
        json.append("],\"enlaces\":[");
        for (int i = 0; i < enlaces.size(); i++) {
            if (i > 0) json.append(',');
            Enlace e = enlaces.get(i);
            json.append("{\"chave\":").append(aspas(e.origem() + ":" + e.destino()))
                    .append(",\"origem\":").append(aspas(e.origem()))
                    .append(",\"destino\":").append(aspas(e.destino()))
                    .append(",\"ativo\":").append(e.ativo())
                    .append(",\"operacional\":").append(rede.enlaceOperacional(e))
                    .append(",\"latencia\":").append(e.latenciaMs())
                    .append('}');
        }
        json.append("],\"componentes\":").append(listaDeListas(rede.componentesConexos()))
                .append(",\"pontosCriticos\":").append(lista(rede.pontosUnicosDeFalha()))
                .append(",\"semAcesso\":").append(lista(impacto.equipamentosSemAcesso()))
                .append(",\"setoresAfetados\":").append(lista(impacto.setoresAfetados()))
                .append(",\"bfs\":").append(lista(rede.percorrerEmLargura("RTR-01")))
                .append(",\"dfs\":").append(lista(analise.percorrerEmProfundidade("RTR-01")))
                .append(",\"caminho\":").append(lista(caminho.equipamentos()))
                .append(",\"latencia\":").append(caminho.existe() ? caminho.latenciaMs() : "null")
                .append(",\"historico\":").append(lista(rede.listarHistorico()))
                .append('}');
        return json.toString();
    }

    private static String lista(List<String> itens) {
        List<String> valores = new ArrayList<>();
        for (String item : itens) valores.add(aspas(item));
        return "[" + String.join(",", valores) + "]";
    }

    private static String listaDeListas(List<List<String>> grupos) {
        List<String> valores = new ArrayList<>();
        for (List<String> grupo : grupos) valores.add(lista(grupo));
        return "[" + String.join(",", valores) + "]";
    }

    private static String aspas(String texto) {
        if (texto == null) return "null";
        return "\"" + texto.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }
}
