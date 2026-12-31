package com.somatrem.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.somatrem.app.data.model.AppLanguage
import com.somatrem.app.data.model.LocalAppStrings
import java.text.Normalizer

private data class ManualCardData(
    val tabIndex: Int,
    val title: String,
    val topic: String,
    val bullets: List<String>
)

private data class ManualContentPack(
    val tabs: List<String>,
    val searchPlaceholder: String,
    val clearLabel: String,
    val suggestionsLabel: String,
    val quickSuggestions: List<String>,
    val tipTitle: String,
    val tipBody: String,
    val emptyTitle: String,
    val emptyBody: String,
    val resultsCount: (Int) -> String,
    val cards: List<ManualCardData>
)

private fun normalizeForSearch(text: String): String {
    val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
    return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase()
}

private fun manualContentFor(language: AppLanguage): ManualContentPack = when (language) {
    AppLanguage.PT -> ManualContentPack(
        tabs = listOf("Buscar", "Início", "Compra", "Travamentos", "Fim", "FAQ"),
        searchPlaceholder = "Buscar por palavra, frase ou assunto...",
        clearLabel = "Limpar",
        suggestionsLabel = "Sugestões rápidas:",
        quickSuggestions = listOf("duplo", "comprar", "público", "horário", "pontos", "rodadas"),
        tipTitle = "Dica de busca",
        tipBody = "Digite qualquer palavra, frase ou assunto (ex.: \"duplo aberto\", \"quantas peças\", \"sentido horário\") para filtrar as regras e o FAQ na hora.",
        emptyTitle = "Nenhum resultado encontrado",
        emptyBody = "Tente outra palavra-chave mais curta, como: duplo, compra, público, pontos, horário ou rodadas.",
        resultsCount = { "$it resultado(s) encontrado(s)" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "1. Visão Geral",
                topic = "inicio objetivo trem mexicano",
                bullets = listOf(
                    "Cada jogador monta sua própria linha de trem, e existe também o Trem Mexicano (linha pública central onde todos podem jogar).",
                    "O objetivo é ficar sem peças na mão antes dos outros."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Preparação",
                topic = "inicio pecas distribuicao locomotiva monte",
                bullets = listOf(
                    "Use um conjunto duplo-12 (91 peças).",
                    "Locomotiva central: comece com o duplo-12 e desça a cada rodada até o duplo-0 (13 rodadas no total).",
                    "Peças por jogador: 2–4 jogadores = 15 peças; 5–6 jogadores = 12 peças; 7–8 jogadores = 10 peças.",
                    "As peças que sobrarem ficam viradas para baixo formando o monte de compra."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "3. Sentido do Jogo",
                topic = "inicio sentido horario anti-horario direcao",
                bullets = listOf(
                    "O mais comum é jogar no sentido horário, mas vale combinar com o grupo antes de começar (no dominó latino tradicional costuma-se usar o anti-horário)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "4. Início da Rodada",
                topic = "inicio abertura duplo compra primeira jogada",
                bullets = listOf(
                    "Quem tiver o duplo da rodada coloca-o no centro e inicia o jogo.",
                    "Se ninguém tiver, cada jogador compra 1 peça por vez, em turnos, até alguém encontrar um duplo para colocar no centro.",
                    "Atenção: nessa abertura você compra apenas para achar um duplo — a regra normal de abrir o próprio trem ainda não vale."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "Resumo Rápido (6 Passos)",
                topic = "inicio resumo simplificado regras",
                bullets = listOf(
                    "1. Preparação: duplo-12 no centro, distribuir peças e deixar o monte.",
                    "2. Abertura: quem tiver o duplo começa; senão, compram 1 por vez até achar um duplo.",
                    "3. Turno: jogue 1 peça no seu trem, no Trem Mexicano ou em trem público. Sem jogada, compre 1; se ainda não servir, abra seu trem.",
                    "4. Duplo: cubra com mais 1 peça; sem cobertura, compre 1; se ainda não der, seu trem abre e os próximos devem tentar cobrir.",
                    "5. Fim: quem bater marca 0; os demais somam os pontos que sobraram.",
                    "6. Vitória: após as 13 rodadas, vence quem tiver menos pontos."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.1 Na sua vez, jogue 1 peça",
                topic = "compra turno jogar trem proprio mexicano publico aberto",
                bullets = listOf(
                    "A peça precisa combinar com a ponta aberta de uma das linhas permitidas:",
                    "• Sua própria linha (privada);",
                    "• O Trem Mexicano (linha comunitária, sempre pública);",
                    "• A linha de outro jogador que esteja marcada como pública/aberta.",
                    "Você pode jogar direto em um trem público mesmo sem ter jogado antes no seu próprio trem."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.2 Se não puder jogar, compre 1 peça",
                topic = "compra passar abrir trem marcador fechar privado",
                bullets = listOf(
                    "Compre 1 peça do monte. Se ela servir, jogue imediatamente.",
                    "Se ainda não servir, fique com ela e coloque o marcador indicando que seu trem está público (aberto para outros jogadores).",
                    "Para fechar seu trem e torná-lo privado de novo, basta você mesmo jogar uma peça nele em um turno futuro e retirar o marcador."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.4 Como funcionam os trens públicos",
                topic = "compra trem publico privado dono outro jogador",
                bullets = listOf(
                    "O Trem Mexicano é sempre público e dispensa marcador.",
                    "O trem de outro jogador marcado como público aceita jogadas de qualquer participante — não é obrigatório existir um Trem Mexicano separado.",
                    "Jogar no trem aberto de outra pessoa não transfere a propriedade: ele só volta a ser privado quando o dono jogar nele."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "5.3 Regra Especial para Duplos",
                topic = "travamentos duplo cobrir ultima peca",
                bullets = listOf(
                    "Ao jogar um duplo, você deve jogar imediatamente mais 1 peça (não dupla) para \"cobri-lo\".",
                    "Se não conseguir cobrir, compre 1 peça. Se servir, cubra; se não servir, seu turno termina e seu trem fica aberto (público).",
                    "Exceção: se o duplo for a última peça da sua mão, a rodada termina na hora — não precisa cobrir."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "Duplo Aberto (Prioridade Obrigatória)",
                topic = "travamentos duplo aberto prioridade travar",
                bullets = listOf(
                    "Quando um duplo fica sem cobertura, ele está \"aberto\".",
                    "Os próximos jogadores são obrigados a tentar cobri-lo primeiro e não podem jogar em outras linhas.",
                    "Quem não conseguir cobrir compra 1 peça; se ainda assim não conseguir, também abre o próprio trem e passa a vez até alguém cobrir."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "6. Fim da Rodada",
                topic = "fim rodada bater pontos penalizacao",
                bullets = listOf(
                    "Quando alguém joga a última peça da mão, a rodada termina imediatamente.",
                    "Quem bateu marca 0 pontos. Os demais somam os pontos das peças que restaram na mão (penalização)."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "Vitória Final",
                topic = "fim vitoria vencedor menos pontos 13 rodadas",
                bullets = listOf(
                    "Com o conjunto duplo-12, são 13 rodadas (do duplo-12 ao duplo-0).",
                    "Após a última rodada, vence quem tiver a menor soma acumulada no Total Geral."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: O jogo é no sentido horário ou anti-horário?",
                topic = "faq sentido horario anti-horario direcao",
                bullets = listOf(
                    "Geralmente no sentido horário, mas varia conforme o grupo ou região. Combine antes de começar (no dominó latino tradicional costuma ser anti-horário)."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Sem o duplo da rodada, quantas peças eu compro?",
                topic = "faq abertura compra quantas vezes duplo",
                bullets = listOf(
                    "Apenas 1 peça por turno. Na abertura, todos compram 1 por vez até alguém achar um duplo. Durante a partida, quem não tem jogada também compra só 1."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Se eu comprar 1 peça e não puder jogar, fico público?",
                topic = "faq comprar abrir trem publico",
                bullets = listOf(
                    "Sim. Você marca seu trem como público (aberto) e passa a vez. Lembre que o Trem Mexicano é sempre público e comunitário."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Ao jogar um duplo, quantas peças a mais eu jogo?",
                topic = "faq duplo cobrir ultima peca",
                bullets = listOf(
                    "Mais 1 peça (não dupla) para cobrir. Se não tiver, compra 1; se ainda não servir, seu trem fica aberto. Exceção: se o duplo for sua última peça, a rodada acaba na hora."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Posso jogar no trem público antes de sair no meu?",
                topic = "faq saida trem publico proprio primeiro",
                bullets = listOf(
                    "Sim. Não existe obrigação de jogar primeiro no seu próprio trem. Se a peça combinar com um trem público aberto, pode jogar direto nele."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Sem Trem Mexicano, posso jogar no trem aberto de alguém?",
                topic = "faq trem publico aberto outro jogador",
                bullets = listOf(
                    "Sim. Qualquer trem marcado como público está liberado para todos, mesmo sem um Trem Mexicano separado."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Jogar no trem público de outro jogador o torna meu?",
                topic = "faq dono privado marcador",
                bullets = listOf(
                    "Não. O trem continua sendo do dono original e só volta a ficar privado quando o próprio dono jogar nele e tirar o marcador."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quantas rodadas tem o jogo?",
                topic = "faq rodadas duplo 12 vencedor pontos",
                bullets = listOf(
                    "São 13 rodadas (do duplo-12 ao duplo-0). Ganha quem terminar com menos pontos acumulados."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: O que é o \"duplo aberto\"?",
                topic = "faq duplo aberto cobrir prioridade",
                bullets = listOf(
                    "É um duplo que foi jogado mas não pôde ser coberto. Os jogadores seguintes devem tentar cobri-lo primeiro antes de jogar em qualquer outro trem."
                )
            )
        )
    )

    AppLanguage.EN -> ManualContentPack(
        tabs = listOf("Search", "Start", "Draw", "Doubles", "End", "FAQ"),
        searchPlaceholder = "Search by word, phrase, or topic...",
        clearLabel = "Clear",
        suggestionsLabel = "Quick suggestions:",
        quickSuggestions = listOf("double", "draw", "public", "clockwise", "points", "rounds"),
        tipTitle = "Search tip",
        tipBody = "Type any word, phrase, or topic (e.g., \"open double\", \"how many tiles\", \"clockwise\") to filter rules and FAQ instantly.",
        emptyTitle = "No results found",
        emptyBody = "Try a shorter keyword such as: double, draw, public, points, clockwise, or rounds.",
        resultsCount = { "$it result(s) found" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "1. Overview",
                topic = "start goal mexican train overview",
                bullets = listOf(
                    "Each player builds their own train line, and there is also the Mexican Train (a central public line where anyone can play).",
                    "The goal is to run out of tiles before everyone else."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Setup",
                topic = "start setup tiles deal engine boneyard",
                bullets = listOf(
                    "Use a double-12 domino set (91 tiles).",
                    "Center engine: start with double-12 and go down each round to double-0 (13 rounds total).",
                    "Tiles per player: 2–4 players = 15 tiles; 5–6 players = 12 tiles; 7–8 players = 10 tiles.",
                    "Remaining tiles stay face down as the draw pile (boneyard)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "3. Turn Order",
                topic = "start direction clockwise counter-clockwise",
                bullets = listOf(
                    "Clockwise play is most common, though groups can confirm direction before starting (traditional Latin dominoes often play counter-clockwise)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "4. Starting the Round",
                topic = "start opening double draw first turn",
                bullets = listOf(
                    "Whoever holds the round's double places it in the center and starts.",
                    "If nobody has it, players take turns drawing 1 tile until someone finds a double to start the round.",
                    "Note: during this opening phase, drawing is only to find a double — the normal public-train rule does not apply yet."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "Quick Summary (6 Steps)",
                topic = "start summary rules",
                bullets = listOf(
                    "1. Setup: double-12 in center, deal tiles, leave the boneyard.",
                    "2. Opening: player with the double starts; otherwise draw 1 in turn until found.",
                    "3. Turn: play 1 matching tile on your train, Mexican Train, or any public train. If unable, draw 1; if still unable, mark your train public.",
                    "4. Double: play 1 more tile to cover it; if unable, draw 1; if still unable, your train opens and next players must try to cover it.",
                    "5. End: first player out scores 0; others add up remaining pips.",
                    "6. Win: after 13 rounds, lowest total score wins."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.1 Play 1 tile on your turn",
                topic = "draw turn play own train mexican public open",
                bullets = listOf(
                    "The tile must match the open end of an eligible train:",
                    "• Your own (private) train;",
                    "• The Mexican Train (always public);",
                    "• Another player's train marked public/open.",
                    "You can play directly on a public train even if you have not played on your own train yet."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.2 If you cannot play, draw 1 tile",
                topic = "draw pass open train marker close private",
                bullets = listOf(
                    "Draw 1 tile from the boneyard. If it fits, play it immediately.",
                    "If it still does not fit, keep it and place a marker showing your train is public (open for others).",
                    "To make your train private again, simply play a tile on it in a future turn and remove the marker."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.4 How public trains work",
                topic = "draw public private owner other player",
                bullets = listOf(
                    "The Mexican Train is always public and needs no marker.",
                    "Another player's marked public train accepts plays from anyone — an independent Mexican Train is not required.",
                    "Playing on someone else's public train does not make it yours: it only becomes private again when its owner plays on it."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "5.3 Special Rule for Doubles",
                topic = "doubles cover last tile",
                bullets = listOf(
                    "After playing a double, you must immediately play 1 more (non-double) tile to \"cover\" it.",
                    "If you cannot cover it, draw 1 tile. If it fits, cover it; if not, your turn ends and your train becomes public.",
                    "Exception: if the double is your very last tile, the round ends immediately — no cover needed."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "Open Double (Mandatory Priority)",
                topic = "doubles open priority deadlock",
                bullets = listOf(
                    "If a double cannot be covered, it stays \"open\".",
                    "Following players must try to cover that open double first and cannot play on other trains.",
                    "If they cannot cover it, they draw 1 tile; if still unable, they also mark their own train open until someone covers it."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "6. End of Round",
                topic = "end round go out points penalty",
                bullets = listOf(
                    "When a player plays their last tile, the round ends immediately.",
                    "That player scores 0 points. Everyone else adds up the pips left in their hand."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "Final Winner",
                topic = "end winner lowest score 13 rounds",
                bullets = listOf(
                    "A double-12 set has 13 rounds (from double-12 down to double-0).",
                    "After the final round, the player with the lowest cumulative Game Total wins."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Is play clockwise or counter-clockwise?",
                topic = "faq direction clockwise counter-clockwise",
                bullets = listOf(
                    "Usually clockwise, though it varies by group/region. Confirm before starting (traditional Latin dominoes often play counter-clockwise)."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: If nobody has the round's double, how many tiles do I draw?",
                topic = "faq opening draw how many times double",
                bullets = listOf(
                    "Just 1 tile per turn. During opening, players take turns drawing 1 until someone finds a double. During play, you also draw only 1."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: If I draw 1 tile and still cannot play, does my train go public?",
                topic = "faq draw open train public",
                bullets = listOf(
                    "Yes. Mark your train as public (open) and pass. Remember the Mexican Train is always public."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: After playing a double, how many extra tiles do I play?",
                topic = "faq double cover last tile",
                bullets = listOf(
                    "1 more (non-double) tile to cover it. If unable, draw 1; if still unable, your train opens. Exception: if the double is your last tile, the round ends immediately."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Can I play on a public train before starting my own?",
                topic = "faq start public own train first",
                bullets = listOf(
                    "Yes. There is no requirement to play on your own train first. If your tile matches a public train, you may play it directly there."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Without a Mexican Train, can I play on another player's open train?",
                topic = "faq public open other player",
                bullets = listOf(
                    "Yes. Any train marked public is open to all players, even without a separate Mexican Train."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Does playing on someone else's public train make it mine?",
                topic = "faq owner private marker",
                bullets = listOf(
                    "No. It still belongs to the original owner and only turns private again when the owner plays on it and removes the marker."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How many rounds are in a game?",
                topic = "faq rounds double 12 winner points",
                bullets = listOf(
                    "13 rounds (from double-12 to double-0). Lowest total score wins."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: What is an \"open double\"?",
                topic = "faq open double cover priority",
                bullets = listOf(
                    "A double that was played but not covered. Next players must try to cover it first before playing on any other train."
                )
            )
        )
    )

    AppLanguage.ES -> ManualContentPack(
        tabs = listOf("Buscar", "Inicio", "Robo", "Dobles", "Fin", "FAQ"),
        searchPlaceholder = "Buscar por palabra, frase o asunto...",
        clearLabel = "Limpiar",
        suggestionsLabel = "Sugerencias rápidas:",
        quickSuggestions = listOf("doble", "robar", "público", "horario", "puntos", "rondas"),
        tipTitle = "Consejo de búsqueda",
        tipBody = "Escribe cualquier palabra, frase o asunto (ej.: \"doble abierto\", \"cuántas fichas\", \"horario\") para filtrar reglas y FAQ al instante.",
        emptyTitle = "No se encontraron resultados",
        emptyBody = "Prueba una palabra más corta como: doble, robar, público, puntos, horario o rondas.",
        resultsCount = { "$it resultado(s) encontrado(s)" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "1. Visión General",
                topic = "inicio objetivo tren mexicano",
                bullets = listOf(
                    "Cada jugador construye su propia línea de tren y además existe el Tren Mexicano (línea pública central donde todos pueden jugar).",
                    "El objetivo es quedarse sin fichas en la mano antes que los demás."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Preparación",
                topic = "inicio fichas reparto locomotora pozo",
                bullets = listOf(
                    "Usa un juego de dominó doble-12 (91 fichas).",
                    "Locomotora central: empieza con el doble-12 y baja cada ronda hasta el doble-0 (13 rondas en total).",
                    "Fichas por jugador: 2–4 jugadores = 15 fichas; 5–6 jugadores = 12 fichas; 7–8 jugadores = 10 fichas.",
                    "Las fichas restantes quedan boca abajo como pozo para robar."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "3. Sentido del Juego",
                topic = "inicio sentido horario antihorario direccion",
                bullets = listOf(
                    "Lo más común es jugar en sentido horario, pero conviene confirmarlo antes de empezar (el dominó latino tradicional suele jugarse en sentido antihorario)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "4. Inicio de la Ronda",
                topic = "inicio apertura doble robar primer turno",
                bullets = listOf(
                    "Quien tenga el doble de la ronda lo coloca en el centro y comienza.",
                    "Si nadie lo tiene, los jugadores roban 1 ficha por turno hasta que alguien encuentre un doble.",
                    "Importante: en la apertura se roba solo para encontrar un doble; aún no aplica la regla de abrir el propio tren."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "Resumen Rápido (6 Pasos)",
                topic = "inicio resumen reglas",
                bullets = listOf(
                    "1. Preparación: doble-12 en el centro, repartir fichas y dejar el pozo.",
                    "2. Apertura: quien tenga el doble empieza; si no, roban 1 por turno hasta encontrarlo.",
                    "3. Turno: juega 1 ficha en tu tren, en el Tren Mexicano o en un tren público. Si no puedes, roba 1; si tampoco sirve, marca tu tren como público.",
                    "4. Doble: cubre con 1 ficha más; si no puedes, roba 1; si tampoco sirve, tu tren queda abierto y los siguientes deben intentar cubrirlo.",
                    "5. Fin: quien salga primero marca 0; los demás suman los puntos restantes.",
                    "6. Victoria: tras 13 rondas, gana quien tenga menos puntos."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.1 En tu turno, juega 1 ficha",
                topic = "robo turno jugar tren propio mexicano publico abierto",
                bullets = listOf(
                    "La ficha debe coincidir con el extremo abierto de una línea elegible:",
                    "• Tu propio tren (privado);",
                    "• El Tren Mexicano (siempre público);",
                    "• El tren de otro jugador marcado como público/abierto.",
                    "Puedes jugar directo en un tren público aunque aún no hayas jugado en tu propio tren."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.2 Si no puedes jugar, roba 1 ficha",
                topic = "robo pasar abrir tren marcador cerrar privado",
                bullets = listOf(
                    "Roba 1 ficha del pozo. Si sirve, juégala de inmediato.",
                    "Si no sirve, quédatela y pon un marcador indicando que tu tren está público (abierto para otros).",
                    "Para cerrarlo y volverlo privado, juega una ficha en tu tren en un turno futuro y retira el marcador."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5.4 Cómo funcionan los trenes públicos",
                topic = "robo publico privado dueño otro jugador",
                bullets = listOf(
                    "El Tren Mexicano siempre es público y no necesita marcador.",
                    "El tren marcado como público de otro jugador acepta jugadas de cualquiera, sin necesidad de un Tren Mexicano independiente.",
                    "Jugar en el tren público de otra persona no lo convierte en tuyo: solo vuelve a ser privado cuando su dueño juegue en él."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "5.3 Regla Especial para Dobles",
                topic = "dobles cubrir ultima ficha",
                bullets = listOf(
                    "Al jugar un doble, debes jugar inmediatamente 1 ficha más (no doble) para \"cubrirlo\".",
                    "Si no puedes cubrirlo, roba 1 ficha. Si sirve, cúbrelo; si no, termina tu turno y tu tren queda abierto.",
                    "Excepción: si el doble es tu última ficha, la ronda termina de inmediato y no hace falta cubrirlo."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "Doble Abierto (Prioridad Obligatoria)",
                topic = "dobles abierto prioridad bloquear",
                bullets = listOf(
                    "Cuando un doble queda sin cubrir, permanece \"abierto\".",
                    "Los siguientes jugadores están obligados a intentar cubrirlo primero y no pueden jugar en otras líneas.",
                    "Quien no pueda cubrir roba 1 ficha; si tampoco puede, abre su propio tren hasta que alguien lo cubra."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "6. Fin de la Ronda",
                topic = "fin ronda salir puntos penalizacion",
                bullets = listOf(
                    "Cuando alguien juega la última ficha de su mano, la ronda termina de inmediato.",
                    "Ese jugador marca 0 puntos; los demás suman los puntos de las fichas restantes."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "Victoria Final",
                topic = "fin victoria ganador menos puntos 13 rondas",
                bullets = listOf(
                    "Con el juego doble-12 son 13 rondas (del doble-12 al doble-0).",
                    "Tras la última ronda, gana quien tenga la menor suma total."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿El juego es en sentido horario o antihorario?",
                topic = "faq sentido horario antihorario direccion",
                bullets = listOf(
                    "Generalmente horario, aunque varía según el grupo o región. Confírmalo antes de empezar (el dominó latino tradicional suele ser antihorario)."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Si nadie tiene el doble, ¿cuántas fichas robo?",
                topic = "faq apertura robar cuantas veces doble",
                bullets = listOf(
                    "Solo 1 ficha por turno. En la apertura todos roban 1 por turno hasta encontrar un doble. Durante la partida también se roba solo 1."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Si robo 1 ficha y no puedo jugar, ¿quedo público?",
                topic = "faq robar abrir tren publico",
                bullets = listOf(
                    "Sí. Marcas tu tren como público (abierto) y pasas el turno. El Tren Mexicano siempre es público."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Tras jugar un doble, ¿cuántas fichas más juego?",
                topic = "faq doble cubrir ultima ficha",
                bullets = listOf(
                    "1 ficha más (no doble) para cubrirlo. Si no puedes, robas 1; si tampoco sirve, tu tren queda abierto. Excepción: si el doble es tu última ficha, la ronda acaba al instante."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Puedo jugar en un tren público antes de salir en el mío?",
                topic = "faq salida tren publico propio primero",
                bullets = listOf(
                    "Sí. No hace falta jugar primero en tu propio tren. Si coincide con un tren público abierto, puedes jugar directo en él."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Sin Tren Mexicano, ¿puedo jugar en el tren abierto de alguien?",
                topic = "faq tren publico abierto otro jugador",
                bullets = listOf(
                    "Sí. Cualquier tren marcado como público acepta jugadas de todos, aunque no exista un Tren Mexicano separado."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Jugar en el tren público de otro lo vuelve mío?",
                topic = "faq dueño privado marcador",
                bullets = listOf(
                    "No. Sigue siendo de su dueño original y solo vuelve a ser privado cuando el dueño juega en él y quita el marcador."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuántas rondas tiene el juego?",
                topic = "faq rondas doble 12 ganador puntos",
                bullets = listOf(
                    "Son 13 rondas (del doble-12 al doble-0). Gana quien acumule menos puntos."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Qué es el \"doble abierto\"?",
                topic = "faq doble abierto cubrir prioridad",
                bullets = listOf(
                    "Es un doble jugado que no pudo cubrirse. Los siguientes jugadores deben intentar cubrirlo primero antes de jugar en cualquier otro tren."
                )
            )
        )
    )
}

/**
 * Manual completo em tela cheia e totalmente localizado (PT / EN / ES).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickManualBottomSheet(
    language: AppLanguage = AppLanguage.PT,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val pack = remember(language) { manualContentFor(language) }
    var selectedTab by rememberSaveable { mutableIntStateOf(1) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val scrollState = rememberScrollState()

    val searchResults = remember(searchQuery, pack) {
        val norm = normalizeForSearch(searchQuery.trim())
        if (norm.isEmpty()) {
            emptyList()
        } else {
            val tokens = norm.split(Regex("\\s+")).filter { it.isNotBlank() }
            pack.cards.filter { card ->
                val haystack = normalizeForSearch(
                    card.title + " " + card.topic + " " + card.bullets.joinToString(" ")
                )
                haystack.contains(norm) || tokens.all { haystack.contains(it) }
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = s.manualTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.manualSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.closeManual
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pack.tabs.forEachIndexed { index, label ->
                        FilterChip(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            leadingIcon = if (index == 0) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(pack.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = pack.clearLabel)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedTab == 0) {
                        if (searchQuery.isBlank()) {
                            Text(
                                text = pack.suggestionsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pack.quickSuggestions.forEach { term ->
                                    AssistChip(
                                        onClick = { searchQuery = term },
                                        label = { Text(term) }
                                    )
                                }
                            }
                            ManualSectionCard(
                                title = pack.tipTitle,
                                bullets = listOf(pack.tipBody)
                            )
                        } else if (searchResults.isEmpty()) {
                            ManualSectionCard(
                                title = pack.emptyTitle,
                                bullets = listOf(pack.emptyBody)
                            )
                        } else {
                            Text(
                                text = pack.resultsCount(searchResults.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            searchResults.forEach { card ->
                                ManualSectionCard(title = card.title, bullets = card.bullets)
                            }
                        }
                    } else {
                        pack.cards
                            .filter { it.tabIndex == selectedTab }
                            .forEach { card ->
                                ManualSectionCard(title = card.title, bullets = card.bullets)
                            }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.closeManual)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ManualSectionCard(
    title: String,
    bullets: List<String>
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            bullets.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
