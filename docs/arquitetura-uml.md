# Arquitetura do sistema (UML)

![Diagrama de classes da plataforma de redes](arquitetura-uml.svg)

O diagrama usa o formato de classes UML da referência visual, com os nomes, atributos, métodos e relações do **ProjetoRedes-Final**. Os elementos de coleta de lixo da referência não fazem parte deste sistema.

## Como explicar o diagrama

1. **Rede** é o centro da aplicação. Ela cadastra equipamentos, mantém os enlaces e as listas de adjacência, calcula componentes conexos e identifica pontos únicos de falha.
2. **Equipamento** é um vértice. Seu `id` identifica o nó; `status` informa se ele está online, degradado ou offline. **Enlace** é uma aresta com latência, largura de banda e estado.
3. **DescobertaRede** alimenta a rede por simulação, varredura local ou CSV. **AnaliseGrafo** consulta a rede para executar DFS, Dijkstra, matriz de adjacência, redundância e centralidade. A BFS e os componentes conexos ficam em `Rede`.
4. **TabelaHash** localiza equipamentos e adjacências por chave. **MinHeap** organiza a fila de prioridade e também é usado pelo Dijkstra. **HistoricoRede** registra mudanças e seus efeitos.
5. **VisualizadorTopologia** apresenta a interface Swing. **ServidorLocal** apresenta a interface em `localhost`. Ambas usam as mesmas classes de domínio.

O traço pontilhado entre `Enlace` e `Equipamento` indica que o enlace guarda os **IDs** dos extremos; ele não contém referências diretas aos objetos `Equipamento`. O desenho resume os métodos relevantes para a apresentação. `AnaliseImpacto`, `Status` e `TipoEquipamento` foram deixados fora da figura para manter a leitura clara.

## Arquivos

- [SVG vetorial](arquitetura-uml.svg) para ampliar ou inserir na apresentação.
- [PNG](arquitetura-uml.png) para visualizar ou colar em um slide.
- [Gerador](gerar_arquitetura.py) para editar e recriar o SVG: `python docs/gerar_arquitetura.py`.

Fonte: classes verificadas no commit `1542b46` do repositório `SamirMTEC/ProjetoRedes-Final`.
