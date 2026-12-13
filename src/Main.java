import dominio.DescobertaRede;
import dominio.AnaliseGrafo;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;
import estruturas.MinHeap;
import estruturas.TabelaHash;
import ui.VisualizadorTopologia;

import java.util.Comparator;
import java.nio.file.Path;

/**
 * Demonstra descoberta, estruturas de dados, algoritmos e topologia grafica.
 */
public class Main {
    public static void main(String[] args) {
        Rede rede = new Rede("Rede Campus", Path.of("data", "historico.txt"));

        // 1. Descoberta automatica de equipamentos e enlaces
        DescobertaRede descoberta = new DescobertaRede();
        descoberta.descobrirSimulado(rede);
        descoberta.descobrirEnlacesSimulados(rede);
        rede.definirReferencia("RTR-01");

        System.out.println("\n=== Equipamentos cadastrados (tabela hash) ===");
        for (Equipamento e : rede.listarEquipamentos()) {
            System.out.println("  " + e);
        }
        System.out.println("Total: " + rede.totalEquipamentos());

        // 2. Consulta por id (O(1) medio)
        Equipamento encontrado = rede.buscarEquipamento("SV-03");
        System.out.println("\n=== Consulta por id SV-03 ===");
        System.out.println("  " + encontrado);
        System.out.println("Existe FW-99? " + (rede.buscarEquipamento("FW-99") != null));

        // 3. Atualizacao via tabela hash (degrada SV-03 para aparecer em laranja no mapa)
        if (encontrado != null) {
            encontrado.setStatus(Status.DEGRADADO);
            rede.cadastrarEquipamento(encontrado);
            System.out.println("\n=== Apos degradar SV-03 ===");
            System.out.println("  " + rede.buscarEquipamento("SV-03"));
        }

        // 4. Resumo reproduzível dos algoritmos para a apresentação.
        AnaliseGrafo analise = new AnaliseGrafo(rede);
        System.out.println("\n=== Diagnóstico por grafos ===");
        System.out.println("BFS: " + rede.percorrerEmLargura("RTR-01"));
        System.out.println("DFS: " + analise.percorrerEmProfundidade("RTR-01"));
        AnaliseGrafo.Caminho caminho = analise.menorCaminho("RTR-01", "AP-04");
        System.out.println("Menor caminho até AP-04: " + caminho.equipamentos()
                + " | latência: " + caminho.latenciaMs() + " ms");
        System.out.println("Componentes: " + rede.componentesConexos());
        System.out.println("Pontos únicos de falha: " + rede.pontosUnicosDeFalha());
        System.out.println("Centralidade: " + analise.centralidadeIntermediacao());
        System.out.println("Possui ciclo ativo? " + analise.possuiCiclo());

        // 5. Abre a janela, exceto quando solicitado apenas o resumo no terminal.
        if (args.length == 0 || !"--console".equals(args[0])) {
            VisualizadorTopologia.exibir(rede);
        }

        // 6. Fila de prioridade (min-heap): menor prioridade primeiro
        System.out.println("\n=== Processamento por prioridade (min-heap) ===");
        while (rede.tamanhoFilaPrioridade() > 0) {
            Equipamento prox = rede.proximoPorPrioridade();
            System.out.println("  -> " + prox);
        }

        // 7. MinHeap e TabelaHash usados diretamente (exemplos avulsos)
        System.out.println("\n=== TabelaHash direta (nomes de setores) ===");
        TabelaHash<String, Integer> setores = new TabelaHash<>();
        setores.put("Backbone", 3);
        setores.put("Setor A", 10);
        setores.put("Data Center", 7);
        System.out.println("  Setor A = " + setores.get("Setor A"));
        System.out.println("  Contem 'Nuvem'? " + setores.containsKey("Nuvem"));
        System.out.println("  Remove 'Backbone' = " + setores.remove("Backbone"));
        System.out.println("  Tamanho = " + setores.size());

        System.out.println("\n=== MinHeap direta (numeros) ===");
        MinHeap<Integer> numeros = new MinHeap<>();
        numeros.offer(40);
        numeros.offer(10);
        numeros.offer(30);
        numeros.offer(20);
        while (!numeros.isEmpty()) {
            System.out.println("  " + numeros.poll());
        }

        // Heap com comparador custom (ordem reversa = max-heap comportamento)
        MinHeap<Integer> reverso = new MinHeap<>(Comparator.<Integer>reverseOrder());
        reverso.offer(1);
        reverso.offer(5);
        reverso.offer(3);
        System.out.println("  Heap com ordem reversa (maior primeiro): " + reverso.poll()
                + ", " + reverso.poll() + ", " + reverso.poll());

        System.out.println("\n=== Fim da demonstracao ===");
    }
}
