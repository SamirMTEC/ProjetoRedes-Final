package dominio;

import estruturas.MinHeap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Algoritmos aplicados aos nós disponíveis e enlaces operacionais da rede. */
public class AnaliseGrafo {
    private final Rede rede;

    public AnaliseGrafo(Rede rede) {
        this.rede = rede;
    }

    public record Caminho(List<String> equipamentos, double latenciaMs) {
        public Caminho {
            equipamentos = List.copyOf(equipamentos);
        }

        public boolean existe() {
            return !equipamentos.isEmpty();
        }
    }

    public record MatrizAdjacencia(List<String> equipamentos, List<List<Double>> latenciasMs) {
        public MatrizAdjacencia {
            equipamentos = List.copyOf(equipamentos);
            latenciasMs = latenciasMs.stream().map(List::copyOf).toList();
        }
    }

    private record Passo(String id, double distancia) implements Comparable<Passo> {
        @Override
        public int compareTo(Passo outro) {
            int comparacao = Double.compare(distancia, outro.distancia);
            return comparacao != 0 ? comparacao : id.compareTo(outro.id);
        }
    }

    private List<String> equipamentosDisponiveis() {
        return rede.listarEquipamentos().stream()
                .filter(e -> e.getStatus() != Status.OFFLINE)
                .map(Equipamento::getId).sorted().toList();
    }

    private boolean disponivel(String id) {
        Equipamento equipamento = rede.buscarEquipamento(id);
        return equipamento != null && equipamento.getStatus() != Status.OFFLINE;
    }

    private String outroExtremo(Enlace enlace, String id) {
        return enlace.origem().equals(id) ? enlace.destino() : enlace.origem();
    }

    private List<String> vizinhos(String id) {
        List<String> resultado = new ArrayList<>();
        for (Enlace enlace : rede.obterEnlacesDoEquipamento(id)) {
            if (rede.enlaceOperacional(enlace)) resultado.add(outroExtremo(enlace, id));
        }
        Collections.sort(resultado);
        return resultado;
    }

    /** Busca em profundidade (DFS) com pilha; retorna a ordem de visita. */
    public List<String> percorrerEmProfundidade(String origem) {
        if (!disponivel(origem)) return List.of();
        List<String> ordem = new ArrayList<>();
        Set<String> visitados = new HashSet<>();
        ArrayDeque<String> pilha = new ArrayDeque<>();
        pilha.push(origem);
        while (!pilha.isEmpty()) {
            String atual = pilha.pop();
            if (!visitados.add(atual)) continue;
            ordem.add(atual);
            List<String> vizinhos = vizinhos(atual);
            for (int i = vizinhos.size() - 1; i >= 0; i--) {
                if (!visitados.contains(vizinhos.get(i))) pilha.push(vizinhos.get(i));
            }
        }
        return ordem;
    }

    /** Dijkstra com o MinHeap do projeto; o peso de cada enlace e a latencia. */
    public Caminho menorCaminho(String origem, String destino) {
        if (!disponivel(origem) || !disponivel(destino)) {
            return new Caminho(List.of(), Double.POSITIVE_INFINITY);
        }
        Map<String, Double> distancias = new HashMap<>();
        Map<String, String> anterior = new HashMap<>();
        MinHeap<Passo> fila = new MinHeap<>();
        distancias.put(origem, 0.0);
        fila.offer(new Passo(origem, 0.0));

        while (!fila.isEmpty()) {
            Passo passo = fila.poll();
            if (passo.distancia() > distancias.getOrDefault(passo.id(), Double.POSITIVE_INFINITY)) {
                continue; // Entrada antiga após encontrar um caminho melhor.
            }
            if (passo.id().equals(destino)) break;
            for (Enlace enlace : rede.obterEnlacesDoEquipamento(passo.id())) {
                if (!rede.enlaceOperacional(enlace)) continue;
                String vizinho = outroExtremo(enlace, passo.id());
                double novaDistancia = passo.distancia() + enlace.latenciaMs();
                if (novaDistancia < distancias.getOrDefault(vizinho, Double.POSITIVE_INFINITY)) {
                    distancias.put(vizinho, novaDistancia);
                    anterior.put(vizinho, passo.id());
                    fila.offer(new Passo(vizinho, novaDistancia));
                }
            }
        }

        if (!distancias.containsKey(destino)) {
            return new Caminho(List.of(), Double.POSITIVE_INFINITY);
        }
        List<String> caminho = new ArrayList<>();
        for (String atual = destino; atual != null; atual = anterior.get(atual)) {
            caminho.add(atual);
        }
        Collections.reverse(caminho);
        return new Caminho(caminho, distancias.get(destino));
    }

    /** Matriz de latências: infinito indica ausência de enlace operacional. */
    public MatrizAdjacencia matrizAdjacencia() {
        List<String> ids = equipamentosDisponiveis();
        Map<String, Integer> indices = new HashMap<>();
        for (int i = 0; i < ids.size(); i++) indices.put(ids.get(i), i);
        List<List<Double>> matriz = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            List<Double> linha = new ArrayList<>();
            for (int j = 0; j < ids.size(); j++) {
                linha.add(i == j ? 0.0 : Double.POSITIVE_INFINITY);
            }
            matriz.add(linha);
        }
        for (Enlace enlace : rede.listarEnlaces()) {
            if (!rede.enlaceOperacional(enlace)) continue;
            int origem = indices.get(enlace.origem());
            int destino = indices.get(enlace.destino());
            matriz.get(origem).set(destino, enlace.latenciaMs());
            matriz.get(destino).set(origem, enlace.latenciaMs());
        }
        return new MatrizAdjacencia(ids, matriz);
    }

    /** Um enlace e redundante se seus extremos continuam ligados sem ele. */
    public List<Enlace> enlacesRedundantes() {
        List<Enlace> redundantes = new ArrayList<>();
        for (Enlace enlace : rede.listarEnlaces()) {
            if (rede.enlaceOperacional(enlace) && existeRotaSemEnlace(enlace)) {
                redundantes.add(enlace);
            }
        }
        return redundantes;
    }

    public boolean possuiCiclo() {
        return !enlacesRedundantes().isEmpty();
    }

    private boolean existeRotaSemEnlace(Enlace ignorado) {
        Set<String> visitados = new HashSet<>();
        ArrayDeque<String> fila = new ArrayDeque<>();
        visitados.add(ignorado.origem());
        fila.add(ignorado.origem());
        while (!fila.isEmpty()) {
            String atual = fila.remove();
            for (Enlace enlace : rede.obterEnlacesDoEquipamento(atual)) {
                if (enlace == ignorado || !rede.enlaceOperacional(enlace)) continue;
                String vizinho = outroExtremo(enlace, atual);
                if (vizinho.equals(ignorado.destino())) return true;
                if (visitados.add(vizinho)) fila.add(vizinho);
            }
        }
        return false;
    }

    /**
     * Centralidade de intermediação não ponderada: quantos caminhos mínimos
     * em saltos passam por cada nó. Usa BFS e divide por 2 para o grafo
     * não direcionado (cada par seria contado nos dois sentidos).
     */
    public Map<String, Double> centralidadeIntermediacao() {
        List<String> ids = equipamentosDisponiveis();
        Map<String, Double> resultado = new LinkedHashMap<>();
        for (String id : ids) resultado.put(id, 0.0);

        for (String origem : ids) {
            ArrayDeque<String> fila = new ArrayDeque<>();
            ArrayDeque<String> ordem = new ArrayDeque<>();
            Map<String, List<String>> predecessores = new HashMap<>();
            Map<String, Integer> distancia = new HashMap<>();
            Map<String, Double> caminhos = new HashMap<>();
            for (String id : ids) predecessores.put(id, new ArrayList<>());
            distancia.put(origem, 0);
            caminhos.put(origem, 1.0);
            fila.add(origem);

            while (!fila.isEmpty()) {
                String atual = fila.remove();
                ordem.push(atual);
                for (String vizinho : vizinhos(atual)) {
                    if (!distancia.containsKey(vizinho)) {
                        distancia.put(vizinho, distancia.get(atual) + 1);
                        fila.add(vizinho);
                    }
                    if (distancia.get(vizinho) == distancia.get(atual) + 1) {
                        caminhos.merge(vizinho, caminhos.get(atual), Double::sum);
                        predecessores.get(vizinho).add(atual);
                    }
                }
            }

            Map<String, Double> dependencia = new HashMap<>();
            while (!ordem.isEmpty()) {
                String atual = ordem.pop();
                for (String predecessor : predecessores.get(atual)) {
                    double parcela = caminhos.get(predecessor) / caminhos.get(atual)
                            * (1.0 + dependencia.getOrDefault(atual, 0.0));
                    dependencia.merge(predecessor, parcela, Double::sum);
                }
                if (!atual.equals(origem)) {
                    resultado.merge(atual, dependencia.getOrDefault(atual, 0.0), Double::sum);
                }
            }
        }
        resultado.replaceAll((id, valor) -> valor / 2.0);
        return resultado;
    }
}
