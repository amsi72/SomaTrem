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
import com.somatrem.app.data.model.LocalAppStrings
import java.text.Normalizer

private data class ManualCardData(
    val tabIndex: Int,
    val title: String,
    val topic: String,
    val bullets: List<String>
)

private fun normalizeForSearch(text: String): String {
    val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
    return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase()
}

private val manualCards = listOf(
    // Aba 1: Início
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

    // Aba 2: Compra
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

    // Aba 3: Travamentos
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

    // Aba 4: Fim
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

    // Aba 5: FAQ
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

/**
 * Manual completo em tela cheia (evita o fechamento acidental ao rolar para baixo
 * que ocorre dentro de ModalBottomSheet).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickManualBottomSheet(onDismiss: () -> Unit) {
    val s = LocalAppStrings.current
    val tabs = listOf("Buscar", "Início", "Compra", "Travamentos", "Fim", "FAQ")
    var selectedTab by rememberSaveable { mutableIntStateOf(1) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val scrollState = rememberScrollState()

    val quickSuggestions = listOf("duplo", "comprar", "público", "horário", "pontos", "rodadas")

    val searchResults = remember(searchQuery) {
        val norm = normalizeForSearch(searchQuery.trim())
        if (norm.isEmpty()) {
            emptyList()
        } else {
            val tokens = norm.split(Regex("\\s+")).filter { it.isNotBlank() }
            manualCards.filter { card ->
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
                    tabs.forEachIndexed { index, label ->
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
                        placeholder = { Text("Buscar por palavra, frase ou assunto...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar")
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
                                text = "Sugestões rápidas:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                quickSuggestions.forEach { term ->
                                    AssistChip(
                                        onClick = { searchQuery = term },
                                        label = { Text(term) }
                                    )
                                }
                            }
                            ManualSectionCard(
                                title = "Dica de busca",
                                bullets = listOf(
                                    "Digite qualquer palavra, frase ou assunto (ex.: \"duplo aberto\", \"quantas peças\", \"sentido horário\") para filtrar as regras e o FAQ na hora."
                                )
                            )
                        } else if (searchResults.isEmpty()) {
                            ManualSectionCard(
                                title = "Nenhum resultado encontrado",
                                bullets = listOf(
                                    "Tente outra palavra-chave mais curta, como: duplo, compra, público, pontos, horário ou rodadas."
                                )
                            )
                        } else {
                            Text(
                                text = "${searchResults.size} resultado(s) encontrado(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            searchResults.forEach { card ->
                                ManualSectionCard(title = card.title, bullets = card.bullets)
                            }
                        }
                    } else {
                        manualCards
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
