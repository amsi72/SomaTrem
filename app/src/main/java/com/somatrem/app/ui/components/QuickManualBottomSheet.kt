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
        tabs = listOf("Buscar", "Início", "Compra", "Duplos", "Fim", "FAQ"),
        searchPlaceholder = "Buscar por palavra, frase ou assunto...",
        clearLabel = "Limpar",
        suggestionsLabel = "Sugestões rápidas:",
        quickSuggestions = listOf("duplo", "dormitório", "50", "abertura", "mexicano", "travado"),
        tipTitle = "Dica de busca",
        tipBody = "Digite qualquer palavra, frase ou assunto (ex.: \"duplo zero\", \"início rápido\", \"satisfazer o duplo\") para filtrar o manual e o FAQ.",
        emptyTitle = "Nenhum resultado encontrado",
        emptyBody = "Tente outra palavra-chave como: duplo, compra, dormitório, abertura, 50, mexicano ou travado.",
        resultsCount = { "$it resultado(s) encontrado(s)" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "1. Configuração e Componentes (Setup)",
                topic = "setup configuracao duplo-12 duplo-15 hub marcadores pecas mao inicial dormitorio boneyard",
                bullets = listOf(
                    "Conjunto de Dominós: Duplo-12 (91 pedras, 2 a 8 jogadores) ou Duplo-15 (136 pedras, 9 a 12 jogadores).",
                    "O Hub (Estação Central): peça central onde o duplo inicial da rodada é posicionado e de onde partem os trilhos.",
                    "Marcadores (Trens): miniaturas de trens/fichas para indicar \"trens abertos\" (públicos).",
                    "Mão inicial (Duplo-12): 2–4 jogadores = 15 pedras; 5–6 jogadores = 12 pedras; 7–8 jogadores = 11 pedras.",
                    "O restante fica virado para baixo formando o \"Dormitório\" (Boneyard / Monte de compra)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Dinâmica de Jogo e Rodadas",
                topic = "inicio rodadas 13 duplo 12 0 hub",
                bullets = listOf(
                    "O jogo tem 13 rodadas, começando com o Duplo 12 e descendo até o Duplo 0.",
                    "Quem tiver o duplo da rodada coloca-o no centro do Hub e inicia. Se ninguém tiver, todos compram do monte até que ele apareça."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "3. O Primeiro Turno (Abertura da Rodada)",
                topic = "inicio primeiro turno abertura moderna torneio bauguess classica parsons 1994 rapido",
                bullets = listOf(
                    "Regra Oficial Moderna (Torneio / David Bauguess): cada jogador joga apenas 1 pedra no próprio trilho pessoal a partir do duplo central.",
                    "Regra Clássica Original (Parsons, 1994 — \"Início Rápido\"): no 1º turno, cada jogador pode baixar quantas pedras conseguir conectar em sequência no próprio trem de uma só vez. A partir do 2º turno, joga-se apenas 1 peça por vez."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "4. Trens Válidos para Jogar",
                topic = "compra trens validos pessoal trem mexicano alheio aberto",
                bullets = listOf(
                    "Após a abertura, em cada turno normal coloque 1 pedra válida em:",
                    "• Seu Trem Pessoal (fechado ou aberto);",
                    "• O Trem Mexicano (trilho comunitário iniciado por qualquer jogador a partir do Hub — só pode existir 1 Trem Mexicano por rodada);",
                    "• Trem Alheio Aberto (qualquer trem de outro jogador que esteja com o marcador)."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5. Compra (Dormitório) e Marcador",
                topic = "compra dormitorio boneyard marcador abrir fechar trilho",
                bullets = listOf(
                    "Sem peça válida na mão: compre 1 única peça do Dormitório.",
                    "Se servir: jogue-a imediatamente. Seu turno acaba e seu trem pessoal continua fechado (sem marcador).",
                    "Se não servir: fique com ela e coloque o marcador no seu trilho pessoal (abrindo-o para os adversários).",
                    "Remoção do marcador: retire o marcador apenas quando, em turno futuro, jogar uma pedra válida no próprio trilho."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "6. Regra dos Duplos (Satisfazer o Duplo)",
                topic = "duplos travamentos satisfazer fechar cobrir jogada extra compra",
                bullets = listOf(
                    "Jogada Extra: quem joga um duplo deve jogar imediatamente uma 2ª peça para \"fechar/cobrir\" o duplo (no próprio duplo ou em outro lugar válido).",
                    "Se não tiver a 2ª peça: compre 1 peça do monte. Se servir para cobrir, jogue-a. Se não servir, coloque o marcador no seu trem pessoal e passe a vez."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "Obrigação de Cobertura (Duplo Aberto)",
                topic = "duplos travamentos aberto obrigacao cobertura prioridade",
                bullets = listOf(
                    "Se um duplo terminar o turno aberto, o próximo jogador é obrigado a cobri-lo.",
                    "Se não tiver a peça necessária, compra 1 do monte; se ainda não puder cobrir, marca seu trem como aberto e passa a vez.",
                    "O duplo deve ser coberto antes que qualquer outro trem do tabuleiro receba jogadas."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "7. Fim da Rodada e Pontuação",
                topic = "fim rodada bateu domino travado pontos duplo zero 50 vencedor 13",
                bullets = listOf(
                    "A rodada termina quando alguém esvazia a mão (Bateu / \"Domino!\") ou quando o monte acaba e ninguém consegue jogar (jogo travado).",
                    "Quem bateu recebe 0 pontos. Os demais somam os pontos das peças restantes na mão.",
                    "Duplo Zero (0-0): vale 50 pontos no padrão oficial (ou 0 em algumas variantes caseiras).",
                    "Vencedor: menor pontuação acumulada ao fim das 13 rodadas."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quantas pedras recebo na mão inicial?",
                topic = "faq mao inicial distribuicao 15 12 11",
                bullets = listOf(
                    "No Duplo-12: 2–4 jogadores = 15 pedras; 5–6 jogadores = 12 pedras; 7–8 jogadores = 11 pedras."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quantos Trens Mexicanos podem existir?",
                topic = "faq trem mexicano comunitario unico",
                bullets = listOf(
                    "Apenas 1 Trem Mexicano por rodada, iniciado a partir do duplo central no Hub com marcador neutro."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quanto vale o Duplo Zero (0-0) que sobrar na mão?",
                topic = "faq duplo zero 0-0 50 pontos variante",
                bullets = listOf(
                    "No padrão oficial vale 50 pontos. Em algumas variantes familiares combina-se valer 0."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Como funciona o primeiro turno?",
                topic = "faq abertura moderna classica inicio rapido",
                bullets = listOf(
                    "Regra Moderna: apenas 1 pedra no próprio trilho. Regra Clássica (1994): quantas pedras conseguir conectar em sequência no 1º turno."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quando retiro o marcador de trem aberto?",
                topic = "faq marcador remover fechar trem",
                bullets = listOf(
                    "Apenas quando você mesmo conseguir jogar uma pedra válida no seu próprio trilho em uma rodada futura."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: O que fazer quando um duplo fica aberto?",
                topic = "faq duplo aberto obrigacao satisfazer cobrir",
                bullets = listOf(
                    "Todos os jogadores seguintes são obrigados a tentar cobri-lo primeiro antes de jogar em qualquer outro trem. Quem não conseguir compra 1 e abre seu trem."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quando termina uma rodada?",
                topic = "faq fim rodada bateu jogo travado",
                bullets = listOf(
                    "Quando alguém esvazia a mão (bate) ou quando o monte acaba e ninguém mais consegue jogar (jogo travado)."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quem vence o jogo?",
                topic = "faq vencedor menor pontuacao 13 rodadas",
                bullets = listOf(
                    "Após as 13 rodadas (do Duplo 12 ao Duplo 0), vence quem tiver a menor soma acumulada no Total Geral."
                )
            )
        )
    )

    AppLanguage.EN -> ManualContentPack(
        tabs = listOf("Search", "Start", "Draw", "Doubles", "End", "FAQ"),
        searchPlaceholder = "Search by word, phrase, or topic...",
        clearLabel = "Clear",
        suggestionsLabel = "Quick suggestions:",
        quickSuggestions = listOf("double", "boneyard", "50", "opening", "mexican", "locked"),
        tipTitle = "Search tip",
        tipBody = "Type any word, phrase, or topic (e.g., \"double zero\", \"fast start\", \"satisfy the double\") to filter rules and FAQ.",
        emptyTitle = "No results found",
        emptyBody = "Try a shorter keyword such as: double, draw, boneyard, opening, 50, mexican, or locked.",
        resultsCount = { "$it result(s) found" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "1. Setup & Components",
                topic = "setup double-12 double-15 hub markers deal boneyard",
                bullets = listOf(
                    "Domino Set: Double-12 (91 tiles, 2–8 players) or Double-15 (136 tiles, 9–12 players).",
                    "The Hub (Center Station): holds the round's starting double and radiates every train track.",
                    "Train Markers: small tokens indicating \"open\" (public) trains.",
                    "Starting Hand (Double-12): 2–4 players = 15 tiles; 5–6 players = 12 tiles; 7–8 players = 11 tiles.",
                    "Remaining tiles stay face down as the Boneyard (draw pile)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Gameplay & Rounds",
                topic = "start rounds 13 double 12 0 hub",
                bullets = listOf(
                    "The game has 13 rounds, starting at Double-12 and stepping down to Double-0.",
                    "Whoever holds the round's double places it in the Hub to start. If nobody has it, players draw until it appears."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "3. First Turn (Round Opening)",
                topic = "start first turn opening modern tournament bauguess classic parsons 1994",
                bullets = listOf(
                    "Modern Official Rule (David Bauguess / Tournament): each player plays only 1 tile on their personal track.",
                    "Classic Original Rule (Parsons, 1994 — \"Fast Start\"): on your first turn, you may lay down as many connected tiles as possible on your own train at once. From turn 2 onward, play 1 tile per turn."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "4. Valid Trains to Play On",
                topic = "draw valid trains personal mexican train open",
                bullets = listOf(
                    "After opening, on each normal turn play 1 valid tile on:",
                    "• Your Personal Train (closed or open);",
                    "• The Mexican Train (community track started with a neutral marker — only 1 per round);",
                    "• Another Player's Open Train (marked public)."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5. Drawing (Boneyard) & Train Marker",
                topic = "draw boneyard marker open close track",
                bullets = listOf(
                    "If you have no valid play: draw 1 single tile from the Boneyard.",
                    "If it fits: play it immediately. Your turn ends and your train remains closed.",
                    "If it does not fit: keep it and place your marker on your train (opening it to others).",
                    "Removing the Marker: remove it only when you play a valid tile on your own track in a future turn."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "6. Doubles Rule (Satisfying the Double)",
                topic = "doubles satisfy cover extra turn draw",
                bullets = listOf(
                    "Extra Play: playing a double requires immediately playing a 2nd tile to \"close/cover\" it (on the double or another valid spot).",
                    "If unable: draw 1 tile. If it covers the double, play it; otherwise mark your train open and pass."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "Open Double Obligation",
                topic = "doubles open obligation priority cover",
                bullets = listOf(
                    "If a double remains uncovered at turn end, the next player must cover it.",
                    "If unable, draw 1; if still unable, mark your own train open and pass.",
                    "The double must be satisfied before any other train can be played on."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "7. End of Round & Scoring",
                topic = "end round domino locked points double zero 50 winner 13",
                bullets = listOf(
                    "A round ends when a player empties their hand (\"Domino!\") or when the boneyard is empty and nobody can play (locked).",
                    "The player who went out scores 0. Everyone else adds up the pips left in hand.",
                    "Double Zero (0-0): worth 50 points officially (or 0 in house variants).",
                    "Winner: lowest cumulative score after 13 rounds."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How many tiles do I get at the start?",
                topic = "faq starting hand deal 15 12 11",
                bullets = listOf("Double-12: 2–4 players = 15 tiles; 5–6 = 12 tiles; 7–8 = 11 tiles.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How many Mexican Trains can exist?",
                topic = "faq mexican train single neutral",
                bullets = listOf("Only 1 Mexican Train per round, marked with a neutral token.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How much is Double Zero (0-0) worth?",
                topic = "faq double zero 0-0 50 points",
                bullets = listOf("Officially 50 points (some house rules treat it as 0).")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How does the first turn work?",
                topic = "faq opening modern classic fast start",
                bullets = listOf("Modern rule: 1 tile only. Classic (1994): as many connected tiles as possible on turn 1.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: When do I remove my open marker?",
                topic = "faq marker remove close",
                bullets = listOf("Only when you play a valid tile on your own track in a future turn.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: What happens if a double is left open?",
                topic = "faq open double obligation cover",
                bullets = listOf("Next players must try to cover it first before playing anywhere else.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: When does a round end?",
                topic = "faq round end domino locked",
                bullets = listOf("When someone plays their last tile or when the board locks with an empty boneyard.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Who wins the game?",
                topic = "faq winner lowest score 13 rounds",
                bullets = listOf("Lowest cumulative Game Total after all 13 rounds wins.")
            )
        )
    )

    AppLanguage.ES -> ManualContentPack(
        tabs = listOf("Buscar", "Inicio", "Robo", "Dobles", "Fin", "FAQ"),
        searchPlaceholder = "Buscar por palabra, frase o asunto...",
        clearLabel = "Limpiar",
        suggestionsLabel = "Sugerencias rápidas:",
        quickSuggestions = listOf("doble", "pozo", "50", "apertura", "mexicano", "bloqueado"),
        tipTitle = "Consejo de búsqueda",
        tipBody = "Escribe cualquier palabra, frase o asunto (ej.: \"doble cero\", \"inicio rápido\", \"satisfacer el doble\") para filtrar el manual y el FAQ.",
        emptyTitle = "No se encontraron resultados",
        emptyBody = "Prueba otra palabra clave como: doble, robo, pozo, apertura, 50, mexicano o bloqueado.",
        resultsCount = { "$it resultado(s) encontrado(s)" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "1. Configuración y Componentes",
                topic = "inicio setup doble-12 doble-15 hub marcadores fichas pozo",
                bullets = listOf(
                    "Juego de Dominó: Doble-12 (91 fichas, 2–8 jugadores) o Doble-15 (136 fichas, 9–12 jugadores).",
                    "El Hub (Estación Central): aloja el doble inicial de la ronda y de allí parten los trenes.",
                    "Marcadores (Trenes): fichas para indicar \"trenes abiertos\" (públicos).",
                    "Mano inicial (Doble-12): 2–4 jugadores = 15 fichas; 5–6 jugadores = 12 fichas; 7–8 jugadores = 11 fichas.",
                    "El resto queda boca abajo como pozo (\"Dormitorio\" / Boneyard)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Dinámica y Rondas",
                topic = "inicio rondas 13 doble 12 0 hub",
                bullets = listOf(
                    "Son 13 rondas, empezando con el Doble 12 y bajando hasta el Doble 0.",
                    "Quien tenga el doble de la ronda lo pone en el Hub. Si nadie lo tiene, roban del pozo hasta que aparezca."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "3. Primer Turno (Apertura)",
                topic = "inicio primer turno apertura moderna clasica parsons 1994 rapido",
                bullets = listOf(
                    "Regla Oficial Moderna (Torneo / David Bauguess): cada jugador coloca solo 1 ficha en su propio tren.",
                    "Regla Clásica Original (Parsons, 1994 — \"Inicio Rápido\"): en el primer turno puedes bajar todas las fichas conectadas que puedas en tu tren. Desde el 2º turno, 1 ficha por vez."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "4. Trenes Válidos para Jugar",
                topic = "robo trenes validos personal mexicano ajeno abierto",
                bullets = listOf(
                    "Tras la apertura, juega 1 ficha válida en:",
                    "• Tu Tren Personal (cerrado o abierto);",
                    "• El Tren Mexicano (comunitario con marcador neutro — solo 1 por ronda);",
                    "• Tren Ajeno Abierto (cualquier tren marcado como público)."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "5. Robo (Pozo) y Marcador de Tren",
                topic = "robo pozo marcador abrir cerrar tren",
                bullets = listOf(
                    "Sin ficha válida: roba 1 sola ficha del pozo.",
                    "Si sirve: juégala de inmediato; tu tren sigue cerrado.",
                    "Si no sirve: guárdala y coloca el marcador abriendo tu tren a los demás.",
                    "Retirar marcador: solo cuando juegues una ficha válida en tu propio tren en un turno futuro."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "6. Regla de los Dobles (Satisfacer el Doble)",
                topic = "dobles satisfacer cubrir jugada extra robo",
                bullets = listOf(
                    "Jugada Extra: al jugar un doble debes jugar inmediatamente una 2ª ficha para cubrirlo.",
                    "Si no tienes: roba 1 ficha. Si sirve, cúbrelo; si no, marca tu tren abierto y pasa."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "Obligación de Cobertura (Doble Abierto)",
                topic = "dobles abierto obligacion prioridad",
                bullets = listOf(
                    "Si un doble queda abierto, el siguiente jugador está obligado a cubrirlo.",
                    "Si no puede, roba 1; si sigue sin poder, abre su tren y pasa.",
                    "El doble debe cubrirse antes de jugar en cualquier otro tren."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "7. Fin de la Ronda y Puntuación",
                topic = "fin ronda domino bloqueado puntos doble cero 50 ganador 13",
                bullets = listOf(
                    "La ronda termina cuando alguien se queda sin fichas (\"¡Dominó!\") o cuando el pozo se acaba y nadie puede jugar.",
                    "Quien salió marca 0; los demás suman los puntos restantes.",
                    "Doble Cero (0-0): vale 50 puntos oficialmente (o 0 en variantes).",
                    "Ganador: menor puntaje acumulado tras las 13 rondas."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuántas fichas recibo al inicio?",
                topic = "faq mano inicial 15 12 11",
                bullets = listOf("Doble-12: 2–4 jugadores = 15 fichas; 5–6 = 12; 7–8 = 11.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuántos Trenes Mexicanos puede haber?",
                topic = "faq tren mexicano unico",
                bullets = listOf("Solo 1 Tren Mexicano por ronda, con marcador neutro.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuánto vale el Doble Cero (0-0)?",
                topic = "faq doble cero 50 puntos",
                bullets = listOf("Oficialmente 50 puntos (0 en algunas variantes).")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cómo funciona el primer turno?",
                topic = "faq apertura moderna clasica",
                bullets = listOf("Moderna: 1 ficha. Clásica (1994): todas las fichas conectadas posibles.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuándo quito el marcador de tren abierto?",
                topic = "faq marcador quitar cerrar",
                bullets = listOf("Solo cuando juegues en tu propio tren en una ronda futura.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Qué pasa si queda un doble abierto?",
                topic = "faq doble abierto obligacion",
                bullets = listOf("Los siguientes jugadores deben intentar cubrirlo primero antes de jugar en otro tren.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuándo termina la ronda?",
                topic = "faq fin ronda bloqueado",
                bullets = listOf("Cuando alguien sale o cuando el juego queda bloqueado sin pozo.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Quién gana la partida?",
                topic = "faq ganador menos puntos 13",
                bullets = listOf("Quien tenga menos puntos acumulados tras las 13 rondas.")
            )
        )
    )
}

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
