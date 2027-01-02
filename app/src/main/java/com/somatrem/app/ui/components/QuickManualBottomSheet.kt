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
        tabs = listOf("Buscar", "Início", "Compra", "Duplos", "Fim", "FAQ", "Estratégia", "Variantes"),
        searchPlaceholder = "Buscar por palavra, frase ou assunto...",
        clearLabel = "Limpar",
        suggestionsLabel = "Sugestões rápidas:",
        quickSuggestions = listOf("consulta rápida", "dupla", "público", "50", "modo a", "variantes", "swan drive", "estratégia"),
        tipTitle = "Dica de busca",
        tipBody = "Digite qualquer palavra, frase ou assunto (ex.: \"consulta rápida\", \"duplo zero\", \"trem público\", \"swan drive\", \"parcerias\") para filtrar todo o manual, variantes e FAQ.",
        emptyTitle = "Nenhum resultado encontrado",
        emptyBody = "Tente outra palavra-chave como: dupla, compra, público, modo a, 50, mexicano, variantes ou estratégia.",
        resultsCount = { "$it resultado(s) encontrado(s)" },
        cards = listOf(
            // ABA 1: INÍCIO (começando pela Folha de Consulta Rápida para quem nunca jogou)
            ManualCardData(
                tabIndex = 1,
                title = "Folha de Consulta Rápida (Guia para Iniciantes)",
                topic = "inicio folha consulta rapida resumo iniciantes nunca jogou regra popular",
                bullets = listOf(
                    "Objetivo: ser o primeiro a ficar sem peças na mão; ao fim do jogo, vence quem somar MENOS pontos.",
                    "Distribuição (Duplo-12): 2–4 jog.: 15 peças; 5–6 jog.: 12 peças; 7–8 jog.: 10 peças. As restantes formam o monte de compra.",
                    "Início (Modo A — mais popular): separe o duplo da rodada antes de embaralhar e coloque-o no centro como locomotiva; distribua as peças e comece direto.",
                    "Turno: jogue 1 peça correspondente no seu trem, no Trem Mexicano ou no trem público de outro jogador. Sem jogada? Compre 1 peça; se ainda não puder jogar, marque seu trem como público.",
                    "Duplas: ao jogar uma dupla, jogue imediatamente mais 1 peça para cobri-la. Se não tiver, compre 1; se não conseguir cobrir, seu trem fica público e o próximo jogador é forçado a cobrir.",
                    "Fim e Placar: quem bate (última peça) marca 0 pontos; os demais somam os pontos das peças restantes. São 13 rodadas (duplo-12 até duplo-0) — menos pontos vence!"
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "1. Preparação e Modos de Início",
                topic = "inicio preparacao modo a modo b ordem rodadas sentido horario esquerda duplo-12 duplo-15",
                bullets = listOf(
                    "Conjunto: Duplo-12 (91 peças, 2 a 8 jogadores) ou Duplo-15 (136 peças, 9 a 12 jogadores), estação central (Hub) e 1 marcador de trem por jogador + 1 para o Trem Mexicano.",
                    "Modo A (padrão mais popular): o duplo da rodada é retirado antes do embaralhamento e posicionado no centro do Hub; o jogo começa imediatamente.",
                    "Modo B (alternativo): embaralha-se tudo antes de distribuir; quem tiver o duplo da rodada começa. Se ninguém tiver, cada jogador compra 1 peça por turno até alguém encontrar o duplo.",
                    "Ordem das 13 rodadas: decrescente — duplo-12, 11, 10, 9, ..., até o duplo-0.",
                    "Sentido do jogo: confirme antes da partida (a maioria dos grupos joga em sentido horário; algumas referências clássicas/Wikipedia indicam para a esquerda)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Regras Básicas e Primeiro Turno",
                topic = "inicio regras basicas jogada valida locais primeiro turno abertura sequencia",
                bullets = listOf(
                    "Jogada válida: o número de uma ponta da sua peça deve coincidir exatamente com a ponta livre de um trem elegível.",
                    "Locais elegíveis: seu trem pessoal (privado), o Trem Mexicano (sempre público) ou o trem público de outro jogador (com marcador).",
                    "Primeiro turno (regra popular): na sua primeira vez na rodada, você pode montar seu trem jogando várias peças consecutivas conectadas até não poder mais. Nos turnos seguintes, joga-se apenas 1 peça por vez (exceto ao cobrir duplas).",
                    "Alternativa de Torneio: apenas 1 peça por turno desde a primeira jogada."
                )
            ),

            // ABA 2: COMPRA E TRENS PÚBLICOS/PRIVADOS
            ManualCardData(
                tabIndex = 2,
                title = "3. Monte de Compra (Dormitório)",
                topic = "compra monte dormitorio boneyard sem jogada comprar passar",
                bullets = listOf(
                    "Se você não tiver nenhuma peça válida na mão (ou preferir não jogar onde seria possível, caso seu grupo permita), compre 1 peça do monte.",
                    "Se a peça comprada servir: você pode jogá-la imediatamente e encerrar seu turno sem abrir seu trem.",
                    "Se ainda não puder jogar: guarde a peça na mão, coloque o marcador sobre o seu trem (tornando-o público) e passe a vez."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "4. Trens Públicos, Privados e Trem Mexicano",
                topic = "compra trens publicos privados marcador recuperar fechar trem mexicano",
                bullets = listOf(
                    "Trem Privado (sem marcador): somente o próprio dono pode jogar nele.",
                    "Trem Público (com marcador): qualquer jogador da mesa pode jogar nele no seu turno.",
                    "Como recuperar (fechar) seu trem: você só retira o marcador quando jogar uma peça válida no SEU PRÓPRIO trem público.",
                    "Atenção: jogar no Trem Mexicano ou no trem público de outro adversário NÃO torna o seu trem privado novamente.",
                    "Trem Mexicano: trilho extra iniciado por qualquer jogador com uma peça que combine com a locomotiva central — permanece público durante toda a rodada."
                )
            ),

            // ABA 3: DUPLOS
            ManualCardData(
                tabIndex = 3,
                title = "5. Como Jogar e Cobrir Duplas",
                topic = "duplos duplas perpendicular cobrir satisfazer compra obrigatoria",
                bullets = listOf(
                    "Toda peça dupla é colocada perpendicularmente (atravessada) na ponta do trem.",
                    "Regra de cobertura: quem joga uma dupla deve jogar imediatamente mais 1 peça (não dupla) para cobri-la.",
                    "Se não tiver peça para cobrir: compre 1 peça do monte. Se servir, jogue-a para cobrir; se ainda não servir, marque seu trem como público e passe a vez."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "6. Bloqueio de Dupla Aberta e Exceções",
                topic = "duplos duplas bloqueio forcado excecoes ultima peca dica",
                bullets = listOf(
                    "Bloqueio global: enquanto houver uma dupla aberta na mesa, todos os outros trens ficam bloqueados e o próximo jogador é forçado a tentar cobri-la.",
                    "Se o próximo jogador também não puder cobrir, ele compra 1 peça; se não cobrir, abre o próprio trem e a obrigação passa ao seguinte.",
                    "Exceção 1 (Última peça): se a dupla for a última peça da sua mão, a rodada termina imediatamente com sua vitória (0 pts), sem precisar cobrir.",
                    "Exceção 2 (Peças esgotadas): se todas as peças daquele número já foram jogadas na mesa (impossível cobrir), o bloqueio dessa dupla cai automaticamente.",
                    "Dica prática: jogar uma dupla em um trem público (ou no Trem Mexicano) evita arriscar seu próprio trilho quando você quer pressionar o próximo jogador."
                )
            ),

            // ABA 4: FIM E PONTUAÇÃO
            ManualCardData(
                tabIndex = 4,
                title = "7. Fim da Rodada e Contagem de Pontos",
                topic = "fim pontuacao 0 pontos soma restantes 13 rodadas branco 25 duplo branco 50",
                bullets = listOf(
                    "Quando termina a rodada: assim que alguém joga sua última peça (\"Bateu!\") OU quando o monte de compra esvazia e nenhum jogador consegue jogar.",
                    "Pontuação da rodada: quem esvaziou a mão recebe 0 pontos; todos os outros somam os pontos (pips) de todas as peças que sobraram na mão.",
                    "Valores especiais (combinar antes): na regra oficial do Trem Mexicano, o Duplo em Branco (0-0) vale 50 pontos se sobrar na mão (em algumas versões regionais, qualquer lado branco vale 25 pts, ou 0 pts na contagem simples).",
                    "Campeão da partida: após as 13 rodadas (duplo-12 até duplo-0), vence quem tiver o MENOR Total Geral acumulado."
                )
            ),

            // ABA 5: FAQ AMPLIADO
            ManualCardData(
                tabIndex = 5,
                title = "P: Em que sentido o jogo gira?",
                topic = "faq sentido horario esquerda",
                bullets = listOf("Confirme antes de iniciar: a maioria das mesas joga em sentido horário, embora algumas regras impressas/Wikipedia indiquem para a esquerda.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: E se ninguém tiver o duplo-12 (ou o duplo da rodada)?",
                topic = "faq sem duplo 12 modo a modo b",
                bullets = listOf("No Modo A (padrão), isso nunca ocorre porque o duplo já é separado e posto no centro antes de embaralhar. No Modo B, os jogadores compram 1 peça por turno até alguém tirar o duplo.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Comprei 1 peça do monte e não consegui jogar. O que faço?",
                topic = "faq comprou nao jogou trem publico",
                bullets = listOf("Guarde a peça comprada, coloque seu marcador deixando seu trem público e encerre seu turno.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Joguei uma dupla. Sou obrigado a jogar outra peça?",
                topic = "faq jogou dupla cobrir",
                bullets = listOf("Sim: jogue imediatamente mais 1 peça para cobri-la. Se não tiver, compre 1; se ainda não cobrir, seu trem fica público e o próximo jogador é obrigado a tentar cobrir.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Meu trem está público e joguei em outro trem. Meu trem fecha?",
                topic = "faq trem publico jogar outro lugar continua publico",
                bullets = listOf("Não! Seu trem continua público. Ele só volta a ser privado quando você jogar uma peça válida no seu próprio trem.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: O Trem Mexicano ainda não começou, mas alguém está com trem público. Posso jogar lá?",
                topic = "faq sem trem mexicano alguem publico",
                bullets = listOf("Sim! Qualquer trem marcado como público já pode receber jogadas válidas de qualquer participante, mesmo antes de o Trem Mexicano ser iniciado.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: O que acontece se ninguém conseguir cobrir uma dupla aberta?",
                topic = "faq dupla nao coberta pausa forcada esgotou",
                bullets = listOf("Todos os demais trens ficam pausados e cada jogador, na sua vez, tenta cobrir (ou compra 1 e abre o próprio trem). Se todas as peças daquele número já tiverem saído na mesa, o bloqueio é liberado.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quantas peças cada jogador recebe?",
                topic = "faq distribuicao pecas 15 12 10",
                bullets = listOf("Conjunto Duplo-12: 2 a 4 jogadores = 15 peças; 5 a 6 jogadores = 12 peças; 7 a 8 jogadores = 10 peças (alguns manuais usam 11).")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Posso jogar várias peças de uma vez no primeiro turno?",
                topic = "faq primeiro turno varias pecas",
                bullets = listOf("Sim na regra popular/clássica: no seu 1º turno de cada rodada você pode encadear várias peças no seu próprio trem. Nos turnos seguintes, apenas 1 peça por vez (salvo cobertura de dupla).")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Se minha última peça for uma dupla, preciso cobri-la?",
                topic = "faq ultima peca dupla bateu",
                bullets = listOf("Não. Jogar a dupla como última peça encerra imediatamente a rodada com 0 pontos para você.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quantas rodadas existem e como funciona a pontuação?",
                topic = "faq 13 rodadas pontuacao menor vence",
                bullets = listOf("São 13 rodadas (do duplo-12 ao duplo-0). Quem bate marca 0; os outros somam os pontos que sobraram na mão. Ao final, vence quem tiver menos pontos.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Quanto valem o Duplo Zero (0-0) e o branco?",
                topic = "faq duplo zero 50 branco 25",
                bullets = listOf("Na regra oficial o Duplo Zero (0-0) vale 50 pontos. Em algumas versões regionais cada lado em branco vale 25 pontos (e em mesas casuais pode valer 0). Combinem antes!")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: Como desempatar se dois jogadores terminarem com o mesmo Total Geral?",
                topic = "faq empate desempate",
                bullets = listOf("O critério tradicional é quem conquistou mais rodadas com 0 pontos (batidas); persistindo o empate, vence quem teve a menor pontuação isolada diferente de zero.")
            ),

            // ABA 6: ESTRATÉGIA
            ManualCardData(
                tabIndex = 6,
                title = "Dicas de Estratégia para Vencer",
                topic = "estrategia dicas alto valor trem publico duplas",
                bullets = listOf(
                    "Descarte peças de alto valor primeiro: priorize baixar pedras com 12, 11, 10 e 9 cedo para não ficar com muitos pontos se alguém bater rápido.",
                    "Proteja seu trem privado: evite ficar sem pelo menos uma peça que encaixe na ponta do seu próprio trilho.",
                    "Use duplas de forma ofensiva: baixe duplas quando suspeitar que os adversários não têm aquele número, forçando-os a comprar do monte e abrir seus trens.",
                    "Prefira jogar duplas em trens públicos (ou no Trem Mexicano): se você tiver a peça de cobertura, mantém seu trilho seguro; se jogar para travar a mesa quando não puder cobrir, pelo menos a ponta difícil não fica presa no seu próprio trem.",
                    "Monte uma fila longa no 1º turno: organize sua mão antes de jogar a abertura para encaixar o maior número possível de peças altas de uma só vez."
                )
            ),

            // ABA 7: APÊNDICE DE VARIANTES AO REDOR DO MUNDO
            ManualCardData(
                tabIndex = 7,
                title = "Apêndice de Variantes — Ritmo e Abertura",
                topic = "variantes apendice mundo jogo rapido primeiro turno retardado anuncio ultima peca",
                bullets = listOf(
                    "Jogo Rápido: logo após colocar a dupla inicial no centro, todos os jogadores constroem seus trens pessoais simultaneamente; concluída a abertura, retoma-se a ordem normal de turnos.",
                    "Primeiro Turno Retardado: quem não puder iniciar seu trem no 1º turno compra 1 peça (joga se puder ou passa); na primeira vez em que finalmente conseguir iniciar seu trem em turno futuro, ainda tem direito a baixar várias peças seguidas.",
                    "Anúncio de Última Peça: quando restar apenas 1 peça na mão, o jogador deve bater com ela na mesa para avisar; quem esquecer de anunciar e for notado antes de bater é forçado a comprar 2 peças de penalidade."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Apêndice de Variantes — Regras de Duplas",
                topic = "variantes apendice duplas ramificadas cobranca opcional duplas multiplas sem bloqueio chickenfoot",
                bullets = listOf(
                    "Duplas Ramificadas: após cobrir uma dupla na linha principal, o trilho pode ramificar em duas direções adicionais (usando os quatro lados da dupla, estilo Pé de Galinha / Chickenfoot).",
                    "Cobrança Opcional (Cobertura Livre): a 2ª peça jogada após baixar uma dupla não precisa cobrir a própria dupla — pode ser colocada em qualquer trem elegível da mesa.",
                    "Duplas Múltiplas (Compra Contínua): quem joga uma dupla e não tem como cobri-la deve comprar peças continuamente do monte até encontrar uma peça que a cubra (ou até o monte acabar).",
                    "Sem Bloqueio de Dupla: uma dupla deixada aberta não bloqueia os demais trens; os outros jogadores continuam livres para jogar normalmente em qualquer trilho elegível."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Apêndice de Variantes — Trilhos e Equipes",
                topic = "variantes apendice swan drive parcerias duplas equipes trens particulares sem mexicano",
                bullets = listOf(
                    "Swan Drive: no seu turno, você pode jogar 1 peça no seu próprio trem e, em seguida, continuar jogando em ordem 1 peça em cada trem público subsequente ao redor da mesa.",
                    "Parcerias (Jogo em Duplas): para 4, 6 ou 8 jogadores sentados alternadamente; o trem do seu parceiro conta como extensão do seu próprio trem (você pode jogar nele mesmo quando estiver privado) e os pontos da dupla são somados ao final.",
                    "Trens Particulares: partida disputada apenas com os trens individuais dos jogadores, sem a existência do Trem Mexicano comunitário."
                )
            )
        )
    )

    AppLanguage.EN -> ManualContentPack(
        tabs = listOf("Search", "Start", "Draw", "Doubles", "End", "FAQ", "Strategy", "Variants"),
        searchPlaceholder = "Search by word, phrase, or topic...",
        clearLabel = "Clear",
        suggestionsLabel = "Quick suggestions:",
        quickSuggestions = listOf("quick sheet", "double", "public", "50", "mode a", "variants", "swan drive", "strategy"),
        tipTitle = "Search tip",
        tipBody = "Type any word, phrase, or topic (e.g., \"quick sheet\", \"double zero\", \"public train\", \"swan drive\", \"partnerships\") to filter rules, variants, and FAQ.",
        emptyTitle = "No results found",
        emptyBody = "Try another keyword such as: double, draw, public, mode a, 50, mexican, variants, or strategy.",
        resultsCount = { "$it result(s) found" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "Quick Reference Sheet (Beginner's Guide)",
                topic = "start quick reference sheet summary beginners popular rule",
                bullets = listOf(
                    "Goal: be the first to empty your hand each round; at the end of the game, the LOWEST total score wins.",
                    "Deal (Double-12): 2–4 players: 15 tiles; 5–6 players: 12 tiles; 7–8 players: 10 tiles. Leftover tiles form the draw pile (boneyard).",
                    "Start (Mode A — most popular): remove the round's double before shuffling and place it in the center hub as the engine; deal tiles and start right away.",
                    "Turn: play 1 matching tile on your train, the Mexican Train, or another player's public train. Can't play? Draw 1 tile; if you still can't play, mark your train public.",
                    "Doubles: after playing a double, immediately play 1 more tile to cover it. If unable, draw 1; if still unable, mark your train public and the next player is forced to cover.",
                    "End & Score: going out = 0 points; others sum remaining pips. 13 rounds (double-12 down to double-0) — lowest score wins!"
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "1. Setup & Starting Modes",
                topic = "start setup mode a mode b round order clockwise left double-12",
                bullets = listOf(
                    "Equipment: Double-12 set (91 tiles, 2–8 players) or Double-15 (136 tiles, 9–12 players), center Hub, and train markers.",
                    "Mode A (standard): separate the round's double before shuffling and place it in the center; play begins immediately.",
                    "Mode B (alternative): deal first; whoever holds the round's double starts. If nobody has it, draw 1 tile per turn until drawn.",
                    "Round order: 13 rounds from Double-12, 11, 10, ..., down to Double-0.",
                    "Turn direction: confirm before playing (Wikipedia notes \"to the left\", while many groups play clockwise)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Basic Rules & First Turn",
                topic = "start basic rules valid play locations first turn chain",
                bullets = listOf(
                    "Valid play: matching pip number against the open end of an eligible train.",
                    "Eligible trains: your personal (private) train, another player's public train, or the Mexican Train (always public).",
                    "First turn (popular rule): you may play a continuous chain of matching tiles on your personal train until you can play no more; afterwards, 1 tile per turn (except doubles).",
                    "Tournament option: 1 tile per turn starting from turn 1."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "3. Drawing from the Boneyard",
                topic = "draw boneyard no play marker pass",
                bullets = listOf(
                    "When you have no valid play, draw 1 tile from the boneyard.",
                    "If playable, play it immediately; your train stays private.",
                    "If still unable to play, keep the tile and place your marker on your train (making it public)."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "4. Public / Private Trains & Mexican Train",
                topic = "draw public private trains recover close mexican train",
                bullets = listOf(
                    "Private train: only the owner may play on it.",
                    "Public train: any player may play on it.",
                    "Recovering privacy: your train becomes private again ONLY when you play a tile on your own public train.",
                    "Playing on the Mexican Train or someone else's public train does NOT make your own train private.",
                    "Mexican Train: shared community train started off the center engine; remains public all round."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "5. Playing & Covering Doubles",
                topic = "doubles perpendicular cover satisfy extra tile",
                bullets = listOf(
                    "Place doubles perpendicularly across the train.",
                    "After playing a double, immediately play 1 non-double tile to cover it.",
                    "If unable: draw 1 tile; if still unable, mark your train public and the next player is forced to cover it."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "6. Open Double Lock & Exceptions",
                topic = "doubles open lock forced exceptions last tile tip",
                bullets = listOf(
                    "An uncovered double freezes all other trains until someone covers it.",
                    "Exceptions: playing a double as your very last tile ends the round immediately; if all matching tiles have already been played, the lock is lifted.",
                    "Tip: playing doubles on public trains avoids risking opening your own train."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "7. End of Round & Scoring",
                topic = "end scoring zero sum 13 rounds blank 25 double blank 50",
                bullets = listOf(
                    "A round ends when someone plays their last tile, or when the boneyard is empty and nobody can play.",
                    "Going out = 0 points; other players sum all pips remaining in hand.",
                    "13 rounds total (Double-12 to Double-0); lowest cumulative score wins.",
                    "Special values (some versions): blank end = 25 pts; Double-Blank (0-0) = 50 pts."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Which direction does play move?",
                topic = "faq direction clockwise left",
                bullets = listOf("Confirm before starting — most groups play clockwise, while some rulebooks specify to the left.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: What if nobody has Double-12?",
                topic = "faq no double-12 mode a mode b",
                bullets = listOf("Mode A: it is already placed in the center before dealing. Mode B: players draw 1 tile per turn until someone draws it.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: Drawn a tile and still can't play?",
                topic = "faq drew cant play public",
                bullets = listOf("Keep the tile and place a marker on your train, making it public.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: What happens after I play a double?",
                topic = "faq played double cover",
                bullets = listOf("Play 1 more tile immediately to cover it; if unable, draw 1; if still unable, your train becomes public and the next player must cover it.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: My train is public and I play elsewhere — does it close?",
                topic = "faq public train play elsewhere",
                bullets = listOf("No, it remains public until you play directly on your own train.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: No Mexican Train yet, but someone's train is public — can I play there?",
                topic = "faq no mexican train someone public",
                bullets = listOf("Yes! You can play on any public train at any time.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: What if an open double goes uncovered?",
                topic = "faq uncovered double exhausted",
                bullets = listOf("All other trains stay locked while players try to cover it in turn. If no matching tiles remain in the game, the lock drops.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How many tiles are dealt?",
                topic = "faq deal count 15 12 10",
                bullets = listOf("Double-12: 2–4 players = 15 tiles; 5–6 = 12 tiles; 7–8 = 10 tiles.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: What if my last tile is a double?",
                topic = "faq last tile double",
                bullets = listOf("The round ends immediately with 0 points for you — no cover needed.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "Q: How many rounds and how does scoring work?",
                topic = "faq 13 rounds scoring",
                bullets = listOf("13 rounds (Double-12 to Double-0). Last tile out = 0; others sum remaining tiles; lowest total score wins.")
            ),
            ManualCardData(
                tabIndex = 6,
                title = "Winning Strategy Tips",
                topic = "strategy tips high value public doubles",
                bullets = listOf(
                    "Play high-value tiles first (12s, 11s, 10s) to minimize penalty points if someone goes out early.",
                    "Avoid leaving your personal train public.",
                    "Use doubles strategically to force opponents to draw from the boneyard.",
                    "Prefer playing doubles on public trains to pressure opponents without risking your own track."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Worldwide Variants Appendix — Pace & Opening",
                topic = "variants appendix fast game delayed first turn last tile tap",
                bullets = listOf(
                    "Fast Game: after placing the starting double, everyone builds their initial train simultaneously, then normal turns resume.",
                    "Delayed First Turn: if you can't start on turn 1, draw 1 (start or pass); whenever you first start your train later, you may still lay multiple tiles.",
                    "Last Tile Tap: tap the table when down to 1 tile; failing to announce it forces a 2-tile penalty draw if caught."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Worldwide Variants Appendix — Doubles",
                topic = "variants appendix branching doubles optional cover multiple doubles no double lock",
                bullets = listOf(
                    "Branching Doubles: after covering a double, trains may branch in two extra directions (all four sides).",
                    "Optional Cover: the follow-up tile after a double may be played on any eligible train.",
                    "Multiple Doubles (Continuous Draw): keep drawing from the boneyard until you draw a tile that covers your double.",
                    "No Double Lock: an uncovered double does not block other trains."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Worldwide Variants Appendix — Tracks & Teams",
                topic = "variants appendix swan drive partnerships private trains",
                bullets = listOf(
                    "Swan Drive: play on your own train and then, in order, 1 tile on each subsequent public train.",
                    "Partnerships: 4, 6, or 8 players in teams of two; your partner's train counts as your own.",
                    "Private Trains Only: played without a shared Mexican Train."
                )
            )
        )
    )

    AppLanguage.ES -> ManualContentPack(
        tabs = listOf("Buscar", "Inicio", "Robo", "Dobles", "Fin", "FAQ", "Estrategia", "Variantes"),
        searchPlaceholder = "Buscar por palabra, frase o asunto...",
        clearLabel = "Limpiar",
        suggestionsLabel = "Sugerencias rápidas:",
        quickSuggestions = listOf("consulta rápida", "doble", "público", "50", "modo a", "variantes", "swan drive", "estrategia"),
        tipTitle = "Consejo de búsqueda",
        tipBody = "Escribe cualquier palabra, frase o asunto (ej.: \"consulta rápida\", \"doble cero\", \"tren público\", \"swan drive\", \"parejas\") para filtrar reglas, variantes y FAQ.",
        emptyTitle = "No se encontraron resultados",
        emptyBody = "Prueba otra palabra clave como: doble, robo, público, modo a, 50, mexicano, variantes o estrategia.",
        resultsCount = { "$it resultado(s) encontrado(s)" },
        cards = listOf(
            ManualCardData(
                tabIndex = 1,
                title = "Hoja de Consulta Rápida (Guía para Principiantes)",
                topic = "inicio hoja consulta rapida resumen principiantes regla popular",
                bullets = listOf(
                    "Objetivo: quedarse sin fichas primero; al final gana quien tenga MENOS puntos.",
                    "Reparto (Doble-12): 2–4 jug.: 15 fichas; 5–6 jug.: 12 fichas; 7–8 jug.: 10 fichas. Las restantes forman el pozo de robo.",
                    "Inicio (Modo A — más popular): separa el doble de la ronda antes de barajar y colócalo en el centro como locomotora; reparte y empieza directo.",
                    "Turno: juega 1 ficha coincidente en tu tren, en el Tren Mexicano o en el tren público de otro. Si no puedes: roba 1; si aún no puedes, marca tu tren como público.",
                    "Dobles: tras jugar un doble, juega 1 ficha más para cubrirlo. Si no puedes: roba 1; si aún no puedes, tren público y el siguiente jugador está obligado a cubrir.",
                    "Fin y Puntaje: última ficha = 0 puntos; los demás suman sus fichas restantes. 13 rondas (doble-12 a doble-0) — ¡menos puntos gana!"
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "1. Preparación y Modos de Inicio",
                topic = "inicio preparacion modo a modo b orden rondas sentido horario izquierda",
                bullets = listOf(
                    "Equipo: Doble-12 (91 fichas, 2–8 jugadores) o Doble-15 (136 fichas, 9–12 jugadores), estación central (Hub) y marcadores.",
                    "Modo A (estándar): el doble de la ronda se retira antes de barajar y va al centro; el juego comienza de inmediato.",
                    "Modo B (alternativo): repartir primero; quien tenga el doble empieza; si nadie lo tiene, roban 1 ficha por turno hasta hallarlo.",
                    "Orden de rondas: 13 rondas desde doble-12, 11, 10, ..., hasta doble-0.",
                    "Sentido: confirmar antes del juego (muchos grupos juegan en sentido horario; Wikipedia indica hacia la izquierda)."
                )
            ),
            ManualCardData(
                tabIndex = 1,
                title = "2. Reglas Básicas y Primer Turno",
                topic = "inicio reglas basicas jugada valida lugares primer turno cadena",
                bullets = listOf(
                    "Jugada válida: el número del extremo coincide con el extremo libre de un tren elegible.",
                    "Lugares elegibles: tu tren personal (privado), un tren público ajeno o el Tren Mexicano (siempre público).",
                    "Primer turno (regla popular): puedes jugar varias fichas consecutivas en tu tren hasta no poder más; después, 1 ficha por turno (salvo dobles).",
                    "Opción de torneo: 1 sola ficha desde el primer turno."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "3. Robo del Pozo",
                topic = "robo pozo sin jugada marcador pasar",
                bullets = listOf(
                    "Sin jugada válida: roba 1 ficha del pozo.",
                    "Si puedes jugarla, hazlo de inmediato y tu tren sigue privado.",
                    "Si aún no puedes jugar, consérvala y marca tu tren como público."
                )
            ),
            ManualCardData(
                tabIndex = 2,
                title = "4. Trenes Públicos, Privados y Tren Mexicano",
                topic = "robo trenes publicos privados recuperar cerrar tren mexicano",
                bullets = listOf(
                    "Privado: solo su dueño puede jugar en él.",
                    "Público: cualquier jugador puede jugar en él.",
                    "Recuperar privacidad: únicamente cuando el dueño juega en su propio tren público.",
                    "Jugar en otro tren o en el Tren Mexicano NO vuelve privado tu tren.",
                    "Tren Mexicano: tren comunitario siempre público iniciado desde la locomotora central."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "5. Cómo Jugar y Cubrir Dobles",
                topic = "dobles perpendicular cubrir satisfacer ficha extra",
                bullets = listOf(
                    "El doble se coloca perpendicular al tren.",
                    "Tras jugar un doble: juega inmediatamente 1 ficha más (no doble) para cubrirlo.",
                    "Si no puedes: roba 1; si aún no puedes, tu tren queda público y el siguiente jugador es forzado a cubrir."
                )
            ),
            ManualCardData(
                tabIndex = 3,
                title = "6. Bloqueo por Doble Abierto y Excepciones",
                topic = "dobles abierto bloqueo excepciones ultima ficha consejo",
                bullets = listOf(
                    "Un doble abierto bloquea todos los demás trenes hasta ser cubierto.",
                    "Excepciones: un doble jugado como última ficha cierra la ronda de inmediato; si ya no quedan fichas de ese número, el bloqueo cae.",
                    "Consejo: jugar dobles en trenes públicos evita arriesgar tu propio tren."
                )
            ),
            ManualCardData(
                tabIndex = 4,
                title = "7. Fin de Ronda y Puntuación",
                topic = "fin puntuacion cero suma 13 rondas blanco 25 doble blanco 50",
                bullets = listOf(
                    "Fin: alguien juega su última ficha o el pozo se vacía y nadie puede jugar.",
                    "Quien vació su mano: 0 puntos. Los demás suman los puntos de sus fichas restantes.",
                    "13 rondas (doble-12 a doble-0); gana quien acumule menos puntos.",
                    "Valores especiales (algunas versiones): blanco = 25 pts; doble blanco (0-0) = 50 pts."
                )
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿En qué sentido se juega?",
                topic = "faq sentido horario izquierda",
                bullets = listOf("Confirmar antes de empezar (suele jugarse en sentido horario; algunas fuentes indican a la izquierda).")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Qué pasa si nadie tiene el doble-12?",
                topic = "faq sin doble-12 modo a modo b",
                bullets = listOf("Modo A: ya está en el centro desde el inicio. Modo B: se roba 1 ficha por turno hasta encontrarlo.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Robé y no pude jugar?",
                topic = "faq robo sin jugar publico",
                bullets = listOf("Tu tren queda marcado como público.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Qué debo hacer al jugar un doble?",
                topic = "faq jugo doble cubrir",
                bullets = listOf("Jugar 1 ficha más para cubrirlo; si no puedes, roba 1; si aún no, tu tren queda público y el siguiente cubre.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Mi tren es público y juego en otro lugar — se cierra?",
                topic = "faq tren publico otro lugar",
                bullets = listOf("No, sigue público hasta que juegues en tu propio tren.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Sin Tren Mexicano aún, pero alguien está público — puedo jugar ahí?",
                topic = "faq sin tren mexicano alguien publico",
                bullets = listOf("Sí, puedes jugar en el tren público de esa persona.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Qué ocurre si nadie cubre un doble?",
                topic = "faq doble no cubierto",
                bullets = listOf("Pausa forzada en los demás trenes hasta que alguien lo cubra; si ya no quedan fichas correspondientes, se libera.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuántas fichas se reparten?",
                topic = "faq reparto 15 12 10",
                bullets = listOf("Doble-12: 2–4 jug. = 15 fichas; 5–6 = 12; 7–8 = 10.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Si mi última ficha es un doble debo cubrirlo?",
                topic = "faq ultima ficha doble",
                bullets = listOf("No, la ronda termina al instante con 0 puntos para ti.")
            ),
            ManualCardData(
                tabIndex = 5,
                title = "P: ¿Cuántas rondas y cómo se puntúa?",
                topic = "faq 13 rondas puntuacion",
                bullets = listOf("13 rondas (doble-12 a doble-0). Última ficha = 0; otros suman; menos puntos gana.")
            ),
            ManualCardData(
                tabIndex = 6,
                title = "Consejos de Estrategia",
                topic = "estrategia consejos alto valor tren publico dobles",
                bullets = listOf(
                    "Juega primero las fichas de mayor valor (12, 11, 10...).",
                    "Evita dejar tu tren público.",
                    "Usa dobles para forzar a los oponentes a robar del pozo.",
                    "Prefiere jugar dobles en trenes públicos para no comprometer tu propio tren."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Apéndice de Variantes — Ritmo y Apertura",
                topic = "variantes apendice juego rapido primer turno retardado anuncio ultima ficha",
                bullets = listOf(
                    "Juego Rápido: tras colocar el doble inicial, todos construyen simultáneamente su apertura y luego siguen por turnos.",
                    "Primer Turno Retardado: quien no puede abrir roba 1 (abre o pasa); cuando logre abrir por primera vez más adelante, aún puede bajar varias fichas seguidas.",
                    "Anuncio de Última Ficha: al quedar con 1 ficha se golpea la mesa; quien olvide anunciarlo puede ser penalizado robando 2 fichas."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Apéndice de Variantes — Dobles",
                topic = "variantes apendice dobles ramificados cobertura opcional dobles multiples sin bloqueo",
                bullets = listOf(
                    "Dobles Ramificados: tras cubrir un doble, se ramifica en dos direcciones adicionales (cuatro lados).",
                    "Cobertura Opcional: la ficha de cobertura puede jugarse en cualquier tren elegible.",
                    "Dobles Múltiples: se roba continuamente del pozo hasta hallar una ficha que cubra el doble.",
                    "Sin Bloqueo de Doble: un doble abierto no bloquea los demás trenes."
                )
            ),
            ManualCardData(
                tabIndex = 7,
                title = "Apéndice de Variantes — Trenes y Equipos",
                topic = "variantes apendice swan drive parejas asociaciones trenes particulares",
                bullets = listOf(
                    "Swan Drive: juegas en tu propio tren y, en orden, 1 ficha en cada tren público subsiguiente.",
                    "Parejas (Asociaciones): 4, 6 u 8 jugadores en equipos de dos; el tren de tu compañero cuenta como propio.",
                    "Trenes Particulares: partida sin el Tren Mexicano comunitario."
                )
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
