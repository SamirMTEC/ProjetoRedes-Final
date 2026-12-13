import dominio.AnaliseGrafo;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;

public class AnaliseGrafoTest {
    public static void main(String[] args) {
        Rede rede = new Rede("Teste dos algoritmos");
        for (String id : List.of("A", "B", "C", "D")) {
            rede.cadastrarEquipamento(new Equipamento(id));
        }
        rede.adicionarEnlace("A", "B", 1, 100, true);
        rede.adicionarEnlace("B", "C", 1, 100, true);
        AnaliseGrafo analise = new AnaliseGrafo(rede);

        verificar(analise.percorrerEmProfundidade("A").equals(List.of("A", "B", "C")),
                "DFS não deve alcançar o nó isolado D");
        verificar(analise.menorCaminho("A", "C").equipamentos().equals(List.of("A", "B", "C")),
                "Dijkstra deve passar por B");
        verificar(analise.menorCaminho("A", "C").latenciaMs() == 2.0,
                "Latência total deve ser 2 ms");
        verificar(!analise.menorCaminho("A", "D").existe(),
                "Não deve haver caminho até o nó isolado");
        verificar(analise.matrizAdjacencia().equipamentos().equals(List.of("A", "B", "C", "D")),
                "Matriz deve incluir os nós disponíveis em ordem");
        verificar(Double.isInfinite(analise.matrizAdjacencia().latenciasMs().get(0).get(2)),
                "A e C não têm enlace direto");
        verificar(analise.centralidadeIntermediacao().get("B") == 1.0,
                "B está no único caminho mínimo entre A e C");
        verificar(!analise.possuiCiclo() && analise.enlacesRedundantes().isEmpty(),
                "Uma cadeia não tem ciclo nem enlace redundante");

        rede.adicionarEnlace("A", "C", 5, 100, true);
        verificar(analise.menorCaminho("A", "C").equipamentos().equals(List.of("A", "B", "C")),
                "Dijkstra deve preferir 2 ms a 5 ms");
        verificar(analise.possuiCiclo() && analise.enlacesRedundantes().size() == 3,
                "Os três enlaces do triângulo têm caminho alternativo");
        verificar(analise.centralidadeIntermediacao().get("B") == 0.0,
                "Com enlace direto, B deixa de intermediar o caminho em saltos");

        rede.definirEstadoEnlace("A", "C", false);
        verificar(!analise.possuiCiclo(), "Enlace inativo não forma ciclo");
        rede.definirStatusEquipamento("B", Status.OFFLINE);
        verificar(!analise.menorCaminho("A", "C").existe(),
                "Nó offline interrompe o único caminho restante");
        verificar(analise.matrizAdjacencia().equipamentos().equals(List.of("A", "C", "D")),
                "Matriz deve excluir nó offline");

        boolean rejeitou = false;
        try {
            rede.adicionarEnlace("A", "C", -1, 100, true);
        } catch (IllegalArgumentException esperado) {
            rejeitou = true;
        }
        verificar(rejeitou, "Dijkstra exige latências não negativas");
        System.out.println("OK: DFS, Dijkstra, matriz, ciclos, redundância e centralidade");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
