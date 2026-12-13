# Plataforma de diagnóstico de redes com grafos

## Resumo

Este projeto acadêmico representa equipamentos e enlaces de uma rede como um grafo. A aplicação permite simular falhas, identificar desconexões e pontos únicos de falha, calcular caminhos, comparar representações do grafo e registrar mudanças. A avaliação foi feita com uma topologia simulada de seis equipamentos. O sistema é uma demonstração de estruturas de dados e algoritmos; não substitui uma ferramenta de monitoramento de produção.

## Problema e objetivo

Em uma infraestrutura de rede, uma falha pode interromper o acesso de outros equipamentos e setores. O objetivo é responder à pergunta: **como grafos ajudam a localizar falhas e analisar dependências entre equipamentos?** A resposta prática é manter a topologia como um grafo e recalcular os caminhos disponíveis após cada mudança de estado.

## Metodologia

- **Vértices:** equipamentos identificados por ID, IP, tipo, setor, estado e prioridade.
- **Arestas:** enlaces bidirecionais com latência, banda e estado. Um enlace só é operacional quando ele e os dois extremos estão ativos.
- **Armazenamento:** tabela hash própria para localizar equipamentos, lista de adjacências para os percursos e matriz de latências gerada para comparação. O min-heap próprio ordena os equipamentos pela prioridade cadastrada.
- **Cenário:** seis equipamentos e seis enlaces cadastrados pelo simulador; cinco enlaces começam ativos e um enlace redundante começa inativo.
- **Experimento:** comparar a rede inicial com a rede após interromper `RTR-01 ↔ SW-06` ou desligar `SW-06`, usando `RTR-01` como referência de acesso.

As alterações de estado são incrementais: o programa atualiza o nó ou enlace afetado e recalcula as análises a partir da estrutura existente. A descoberta de equipamentos na rede local e a importação CSV também estão disponíveis como métodos, mas a demonstração principal usa dados simulados para ser reproduzível.

## Algoritmos e estruturas

| Recurso | Uso no projeto | Ideia para explicar |
|:---|:---|:---|
| BFS | Componentes e equipamentos alcançáveis | Visita os vizinhos por camadas, usando uma fila. |
| DFS | Percurso em profundidade | Segue um ramo antes de voltar, usando uma pilha. |
| Dijkstra | Caminho de menor latência | Escolhe primeiro a menor distância acumulada, usando o min-heap. Exige latências não negativas. |
| Pontos únicos de falha | Equipamentos críticos | Ignora um nó hipoteticamente; se surgirem mais grupos, ele é crítico. |
| Ciclos e redundância | Caminho alternativo | Ignora um enlace; se seus extremos ainda se conectam, o enlace pertence a um ciclo. |
| Centralidade de intermediação | Importância estrutural | Conta a participação de cada nó nos caminhos mínimos em **número de saltos**; pares de sentidos opostos são divididos por dois. |
| Análise de impacto | Equipamentos e setores afetados | Compara quais nós alcançam a referência antes e depois de uma mudança. |

### Lista e matriz de adjacência

| Representação | Memória | Percorrer vizinhos | Quando é útil |
|:---|:---|:---|:---|
| Lista de adjacências | O(V + E) | O(grau do vértice) | Redes esparsas e mudanças frequentes. É a estrutura principal. |
| Matriz de adjacência | O(V²) | O(V) | Consulta direta do peso entre dois nós. É exibida na aba **Matriz**. |

O plano do professor propõe investigar grafos direcionados e não direcionados. A implementação usa o caso **não direcionado**, porque os enlaces da topologia demonstrativa foram modelados como comunicação nos dois sentidos. Um grafo direcionado seria apropriado quando a comunicação de `A` para `B` não implicasse comunicação de `B` para `A`; esse suporte não foi adicionado ao código.

## Resultados reproduzíveis

Execute `java -cp bin Main --console` na raiz do projeto para obter os resultados iniciais. Na topologia simulada:

- Há **um componente conexo** com os seis equipamentos.
- O menor caminho de `RTR-01` até `AP-04` é `RTR-01 → SW-06 → AP-04`, com **7,6 ms**.
- Os pontos únicos de falha são **`RTR-01` e `SW-06`**.
- A centralidade de intermediação por saltos é **9,0** para `RTR-01`, **4,0** para `SW-06` e **0,0** para os demais.
- Não há ciclo formado apenas por enlaces ativos, pois `SW-02 ↔ SW-06` começa inativo. Ao ativá-lo, surge uma rota alternativa no triângulo `RTR-01`–`SW-02`–`SW-06`.
- Ao desligar `SW-06`, `AP-04` perde acesso a `RTR-01`; `SW-06` também fica sem acesso. O setor afetado é **Setor B**. O histórico registra a falha e, após a restauração, os equipamentos recuperados.

## Conclusão

A representação em grafo torna explícitas as conexões e permite identificar automaticamente fragmentação, caminhos e equipamentos críticos. A simulação mostra que `SW-06` é uma dependência para `AP-04`: sua falha separa o ponto de acesso da referência. A tabela hash permite encontrar equipamentos por ID; a lista de adjacências evita percorrer uma matriz inteira em cada expansão da busca.

## Limites do protótipo

- A demonstração usa uma topologia simulada e falhas acionadas na interface; não há verificação contínua de uma rede física.
- A descoberta de enlaces chamada de LLDP/CDP é simulada, sem consulta real a esses protocolos.
- O impacto depende da referência escolhida. Serviços de aplicação não são modelados como entidades separadas.
- O min-heap existente ordena equipamentos por prioridade; ainda não há uma fila própria de eventos críticos.
- O histórico é salvo localmente em `data/historico.txt`. A topologia da demonstração é recriada ao iniciar o programa.

## Roteiro curto para a apresentação

1. Mostrar os seis nós, cinco enlaces ativos, a lista de pontos críticos e o caminho até `AP-04`.
2. Desligar `SW-06` e apontar os dois componentes, os nós com contorno roxo e o Setor B afetado.
3. Abrir a aba **Histórico** para mostrar o evento e reativar `SW-06` para mostrar a recuperação.
4. Abrir **Algoritmos** e **Matriz** para comparar percursos, latência, centralidade e representações.
5. Explicar as limitações do protótipo e o motivo de usar um grafo bidirecional nesta demonstração.
