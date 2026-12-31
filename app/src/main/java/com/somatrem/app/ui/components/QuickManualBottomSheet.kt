package com.somatrem.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickManualBottomSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Início", "Compra", "Travamentos", "Fim")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Manual Rápido — Mexican Train",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Consulta rápida 100% offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        ManualSectionCard(
                            title = "1. Início da Partida",
                            bullets = listOf(
                                "Embaralhe todas as pedras viradas para baixo (monte/compra).",
                                "Cada jogador pega sua mão inicial (duplo-12: 2–4 jogadores = 15 pedras; 5–6 = 12; 7–8 = 11). O restante fica no monte.",
                                "Na 1ª rodada, coloque o Duplo 12 na estação central; depois o Duplo 11, e assim até o Duplo 0.",
                                "Quem tiver a pedra dupla da rodada começa colocando-a no centro. Se ninguém tiver, todos compram até alguém encontrá-la.",
                                "Na 1ª jogada, cada jogador pode descer quantas pedras conseguir conectar em seu próprio trem."
                            )
                        )
                        ManualSectionCard(
                            title = "2. Como Jogar no Seu Turno",
                            bullets = listOf(
                                "Jogue 1 pedra por turno em: (1) seu próprio trem; (2) o Trem Mexicano (trem público, compartilhado por todos); ou (3) o trem de outro jogador que esteja aberto (com o marcador de trem levantado/sinalizado)."
                            )
                        )
                    }
                    1 -> {
                        ManualSectionCard(
                            title = "3. Compra de Peças (Quando Não Tem Jogada)",
                            bullets = listOf(
                                "Se não tiver pedra que encaixe, compre 1 pedra do monte.",
                                "Se servir, jogue-a imediatamente e encerre a vez.",
                                "Se não servir, fique com ela, abra o seu trem (coloque o marcador liberando outros jogadores) e passe a vez.",
                                "Para fechar seu trem novamente, jogue uma pedra nele em um turno futuro e retire o marcador."
                            )
                        )
                    }
                    2 -> {
                        ManualSectionCard(
                            title = "4. Situações em que o Jogo Trava (Duplos)",
                            bullets = listOf(
                                "Ao jogar um duplo: você precisa \"cobrir\" o duplo jogando imediatamente outra pedra do mesmo número sobre ele (no mesmo trem ou em outro aberto).",
                                "Se não conseguir cobrir: compre 1 pedra do monte. Se servir, cubra e encerre a vez. Se não servir, mantenha-a na mão, abra o seu trem e passe a vez.",
                                "Prioridade obrigatória: enquanto houver um duplo aberto em qualquer trem, o próximo jogador é obrigado a cobri-lo primeiro (não pode jogar em outro trem). Se não tiver a pedra, compra 1: se servir, cobre; se não servir, abre o próprio trem e passa a vez.",
                                "Monte vazio + duplo aberto: sem pedras no monte, quem não conseguir cobrir apenas abre seu trem e passa. Se a rodada der a volta completa sem ninguém cobrir, a rodada encerra."
                            )
                        )
                    }
                    3 -> {
                        ManualSectionCard(
                            title = "5. Fim da Rodada e Pontuação",
                            bullets = listOf(
                                "A rodada termina quando um jogador bate (fica sem pedras) ou quando o jogo tranca completamente (monte vazio e ninguém consegue jogar).",
                                "Cada jogador soma os pontos das pedras que sobraram na mão. Quem bateu marca 0.",
                                "Duplo 0 (branca): na regra mais comum vale 0, mas muitos grupos combinam valer 50 pontos.",
                                "Vencedor: após a rodada do 0, vence quem tiver a menor soma no Game Total."
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Fechar manual")
            }

            Spacer(modifier = Modifier.height(12.dp))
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
