"""Gera o diagrama UML em SVG sem dependências externas.

Execute na raiz do projeto: python docs/gerar_arquitetura.py
As caixas resumem atributos e métodos públicos/relevantes das classes reais.
"""

from dataclasses import dataclass
from html import escape
from pathlib import Path


LARGURA, ALTURA = 1920, 1080
AZUL = "#101b73"
CONTORNO = "#303b54"
TEXTO = "#172338"


@dataclass
class Caixa:
    nome: str
    x: int
    y: int
    largura: int
    altura: int
    atributos: list[str]
    metodos: list[str]
    detalhe: str = ""


CAIXAS = [
    Caixa("DescobertaRede", 60, 210, 315, 280, [], [
        "+ descobrirSimulado(rede)",
        "+ descobrirNaRedeLocal(...)",
        "+ descobrirPorArquivo(...)",
        "+ descobrirEnlacesSimulados(rede)",
    ]),
    Caixa("Equipamento", 425, 185, 305, 325, [
        "- String id", "- String ip", "- TipoEquipamento tipo",
        "- Status status", "- String setor", "- int prioridade",
    ], [
        "+ getId()", "+ setStatus(status)",
        "+ compareTo(outro)", "+ equals(obj)",
    ]),
    Caixa("Rede", 785, 185, 350, 385, [
        "- String nome", "- TabelaHash equipamentos", "- List<Enlace> enlaces",
        "- TabelaHash adjacencias", "- MinHeap filaPrioridade", "- HistoricoRede historico",
    ], [
        "+ cadastrarEquipamento(eq)", "+ adicionarEnlace(...)",
        "+ definirStatusEquipamento(...)", "+ componentesConexos()",
        "+ analisarImpacto()", "+ pontosUnicosDeFalha()",
    ]),
    Caixa("Enlace", 1190, 185, 310, 325, [
        "- String origem", "- String destino", "- double latenciaMs",
        "- double larguraBandaMbps", "- boolean ativo",
    ], [
        "+ origem()", "+ destino()", "+ ativo()",
    ], "record"),
    Caixa("AnaliseGrafo", 1545, 210, 315, 330, [
        "- Rede rede",
    ], [
        "+ percorrerEmProfundidade(...)", "+ menorCaminho(...)",
        "+ matrizAdjacencia()", "+ enlacesRedundantes()",
        "+ centralidadeIntermediacao()",
    ]),
    Caixa("TabelaHash<K,V>", 75, 690, 300, 225, [
        "- buckets", "- int size",
    ], ["+ put(chave, valor)", "+ get(chave)", "+ remove(chave)", "+ containsKey(chave)"]),
    Caixa("MinHeap<T>", 425, 690, 305, 225, [
        "- List<T> heap",
    ], ["+ offer(valor)", "+ poll()", "+ peek()"]),
    Caixa("HistoricoRede", 785, 690, 350, 225, [
        "- Path arquivo", "- List<String> eventos",
    ], ["+ registrar(...)", "+ listar()"]),
    Caixa("VisualizadorTopologia", 1190, 690, 310, 225, [
        "- Rede rede", "- AnaliseGrafo analiseGrafo",
    ], ["+ exibir(rede)", "- atualizarDiagnostico()", "# paintComponent(g)"]),
    Caixa("ServidorLocal", 1545, 690, 315, 225, [
        "- Rede rede", "- AnaliseGrafo analise",
    ], ["+ main(args)", "- atender(requisicao)", "- estado()"]),
]


def texto(x: int, y: int, valor: str, tamanho: int = 16, cor: str = TEXTO,
          peso: str = "normal", ancora: str = "start") -> str:
    return (f'<text x="{x}" y="{y}" font-family="Arial, sans-serif" '
            f'font-size="{tamanho}" font-weight="{peso}" fill="{cor}" '
            f'text-anchor="{ancora}">{escape(valor)}</text>')


def caixa(c: Caixa) -> str:
    pedacos = [
        f'<rect x="{c.x}" y="{c.y}" width="{c.largura}" height="{c.altura}" '
        f'fill="white" stroke="{CONTORNO}" stroke-width="2"/>',
        f'<rect x="{c.x}" y="{c.y}" width="{c.largura}" height="42" fill="{AZUL}"/>',
        texto(c.x + c.largura // 2, c.y + 28,
              c.nome + (" «record»" if c.detalhe else ""), 18, "white", "bold", "middle"),
    ]
    y = c.y + 68
    for atributo in c.atributos:
        pedacos.append(texto(c.x + 13, y, atributo, 16))
        y += 24
    if c.atributos:
        divisor = y - 11
        pedacos.append(f'<line x1="{c.x}" y1="{divisor}" x2="{c.x+c.largura}" '
                        f'y2="{divisor}" stroke="{CONTORNO}" stroke-width="1.5"/>')
        y += 13
    for metodo in c.metodos:
        pedacos.append(texto(c.x + 13, y, metodo, 16))
        y += 24
    if y > c.y + c.altura + 1:
        raise ValueError(f"Caixa pequena para {c.nome}: {y} > {c.y+c.altura}")
    return "\n".join(pedacos)


def ligacao(d: str, rotulo: str | None = None, x: int = 0, y: int = 0,
            pontilhada: bool = False, seta: bool = False) -> str:
    estilo = ' stroke-dasharray="8 6"' if pontilhada else ""
    marcador = ' marker-end="url(#seta)"' if seta else ""
    caminho = (f'<path d="{d}" fill="none" stroke="{CONTORNO}" '
               f'stroke-width="2.2"{estilo}{marcador}/>')
    if rotulo:
        caminho += "\n" + texto(x, y, rotulo, 15, "#445269", "bold", "middle")
    return caminho


def losango(pontos: str) -> str:
    return f'<polygon points="{pontos}" fill="{AZUL}" stroke="{AZUL}"/>'


def gerar() -> str:
    partes = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{LARGURA}" '
        f'height="{ALTURA}" viewBox="0 0 {LARGURA} {ALTURA}">',
        '<defs><marker id="seta" markerWidth="10" markerHeight="10" refX="8" '
        'refY="5" orient="auto"><path d="M 0 0 L 10 5 L 0 10 z" '
        f'fill="{CONTORNO}"/></marker></defs>',
        '<rect width="1920" height="1080" fill="#ffffff"/>',
        '<rect width="1920" height="52" fill="#07568a"/>',
        texto(65, 34, "PROJETO DE GRAFOS  /  REDE CAMPUS", 18, "white", "bold"),
        texto(65, 128, "Arquitetura do sistema (UML)", 52, "#07568a"),
        texto(68, 160, "Classes reais do projeto e suas relações principais", 22, "#52647b"),
        # Composição da rede: equipamentos, enlaces e histórico.
        ligacao("M 761 330 H 730"),
        losango("785,330 773,322 761,330 773,338"),
        texto(742, 309, "0..*", 14),
        texto(773, 354, "1", 14),
        ligacao("M 1159 330 H 1190"),
        losango("1135,330 1147,322 1159,330 1147,338"),
        texto(1167, 309, "0..*", 14),
        texto(1147, 354, "1", 14),
        ligacao("M 960 594 V 690", "1", 981, 652),
        losango("960,570 952,582 960,594 968,582"),
        # Descoberta e análise acessam o grafo.
        ligacao("M 218 490 V 615 H 765 V 470 H 782", "cadastra", 500, 605,
                pontilhada=True, seta=True),
        ligacao("M 1545 470 H 1518 V 620 H 1155 V 470 H 1138", "analisa", 1335, 610,
                pontilhada=True, seta=True),
        # Estruturas de dados guardadas em Rede.
        ligacao("M 835 570 V 640 H 225 V 687", "busca por ID", 455, 630, seta=True),
        ligacao("M 900 570 V 655 H 578 V 687", "prioridade", 730, 649, seta=True),
        # Interfaces usam o mesmo domínio.
        ligacao("M 1345 690 V 665 H 1040 V 573", "Swing", 1190, 660,
                pontilhada=True, seta=True),
        ligacao("M 1700 690 V 630 H 1105 V 573", "HTTP local", 1590, 624,
                pontilhada=True, seta=True),
        # Enlace guarda identificadores, não instâncias de Equipamento.
        ligacao("M 1250 185 V 175 H 575 V 182", "IDs dos extremos", 960, 169,
                pontilhada=True, seta=True),
    ]
    partes.extend(caixa(c) for c in CAIXAS)
    partes.extend([
        texto(68, 972, "◆ composição: a Rede mantém os elementos", 18, "#33445d"),
        texto(730, 972, "→ uso / dependência", 18, "#33445d"),
        texto(1240, 972, "- - - referência entre classes", 18, "#33445d"),
        '<line x1="65" y1="999" x2="1855" y2="999" stroke="#cbd5e1"/>',
        texto(65, 1034, "Figura: Diagrama de classes da plataforma de diagnóstico de redes", 23, "#07568a"),
        texto(1855, 1034, "Fonte: código do repositório (commit 1542b46)", 18, "#52647b", ancora="end"),
        "</svg>",
    ])
    return "\n".join(partes)


if __name__ == "__main__":
    destino = Path(__file__).with_name("arquitetura-uml.svg")
    destino.write_text(gerar(), encoding="utf-8")
    print(destino)
