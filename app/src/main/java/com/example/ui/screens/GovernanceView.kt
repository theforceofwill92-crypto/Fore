package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FinanceEngine
import com.example.engine.GovernanceIntegrityEngine
import com.example.model.CongressBloc
import com.example.model.CongressPushType
import com.example.model.GameState
import com.example.model.IntegrityCase
import com.example.model.IntegrityCaseStatus
import com.example.model.IntegrityRuling
import com.example.model.Player
import com.example.model.RuleId
import com.example.model.RulePolicyState
import com.example.model.RuleSportScope
import com.example.model.SportType
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSoft
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

@Composable
fun GovernanceView(
  state: GameState,
  onConveneCongress: () -> Unit,
  onLobbyBloc: (RuleId, CongressBloc, CongressPushType) -> Unit,
  onCallVote: (RuleId) -> Unit,
  onResolveIntegrityCase: (String, IntegrityRuling) -> Unit,
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val rules = remember(state.rulebook) {
    RuleId.entries.mapNotNull { state.rulebook[it.name] }
  }
  val enactedCount = rules.count { it.enacted }
  val openCases = remember(state.openIntegrityCases) {
    state.openIntegrityCases.filter { it.status == IntegrityCaseStatus.OPEN }
  }
  val closedCases = remember(state.openIntegrityCases) {
    state.openIntegrityCases.filter { it.status != IntegrityCaseStatus.OPEN }.take(4)
  }
  val playersById = remember(state.players) { state.players.associateBy { it.id } }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      GovernanceHeroBanner(
        seasonYear = state.seasonYear,
        currentWeek = state.currentWeek,
        congressConvened = state.congressConvenedYear >= state.seasonYear,
        enactedCount = enactedCount,
        totalRules = rules.size.coerceAtLeast(4),
        openCasesCount = openCases.size,
        approval = state.commissionerApproval,
        onConveneCongress = onConveneCongress
      )
    }

    item {
      SectionHeaderRow(
        icon = Icons.Default.HowToVote,
        title = "Annual Rules Congress",
        subtitle = "Players 40% • Clubs 30% • Sponsors 30% (Passes at ≥ 50)"
      )
    }

    items(rules, key = { it.id.name }) { policy ->
      RulePolicyCard(
        policy = policy,
        treasury = state.treasury,
        approval = state.commissionerApproval,
        onLobbyBloc = { bloc, push -> onLobbyBloc(policy.id, bloc, push) },
        onCallVote = { onCallVote(policy.id) }
      )
    }

    item {
      Spacer(modifier = Modifier.height(4.dp))
      SectionHeaderRow(
        icon = Icons.Default.Shield,
        title = "Integrity Unit Docket",
        subtitle = "${openCases.size} open hearing(s) • Scaled by player scandal risk & enacted rules"
      )
    }

    if (openCases.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, TelemetryMint.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = "Clear docket",
              tint = TelemetryMint,
              modifier = Modifier.size(28.dp)
            )
            Column {
              Text(
                text = "Docket Clear",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "No active Integrity Unit investigations. New inquiries open automatically as weeks advance.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    } else {
      items(openCases, key = { it.id }) { item ->
        IntegrityCaseCard(
          integrityCase = item,
          player = playersById[item.playerId],
          onRuling = { ruling -> onResolveIntegrityCase(item.id, ruling) }
        )
      }
    }

    if (closedCases.isNotEmpty()) {
      item {
        Text(
          text = "RECENT RULINGS",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 4.dp)
        )
      }
      items(closedCases, key = { "closed_${it.id}" }) { closed ->
        val pName = playersById[closed.playerId]?.name ?: closed.playerId
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "$pName • ${closed.category.label}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "Week ${closed.week} • Evidence ${closed.evidenceStrength}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            StatusPill(
              label = closed.status.label.uppercase(),
              bg = when (closed.status) {
                IntegrityCaseStatus.SUSPENDED -> AlertSoft
                IntegrityCaseStatus.FINED -> ChampagneWash
                else -> TelemetryMintSoft
              },
              fg = when (closed.status) {
                IntegrityCaseStatus.SUSPENDED -> AlertCrimson
                IntegrityCaseStatus.FINED -> ChampionshipGold
                else -> AugustaEmerald
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GovernanceHeroBanner(
  seasonYear: Int,
  currentWeek: Int,
  congressConvened: Boolean,
  enactedCount: Int,
  totalRules: Int,
  openCasesCount: Int,
  approval: Int,
  onConveneCongress: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = AugustaDeep,
    modifier = Modifier.fillMaxWidth()
  ) {
    Box(
      modifier = Modifier
        .background(
          Brush.linearGradient(
            listOf(AugustaDeep, AugustaEmerald, WimbledonPurple.copy(alpha = 0.85f))
          )
        )
        .padding(18.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Gavel,
                contentDescription = "Rules Congress",
                tint = BurnishedAmber,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "GOVERNANCE & INTEGRITY",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                ),
                color = BurnishedAmber
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "S$seasonYear Rules Congress",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = Color.White
            )
            Text(
              text = if (congressConvened) {
                "Session live • Blocs calibrated for floor voting"
              } else {
                "Auto-convenes Week ${GovernanceIntegrityEngine.CONGRESS_WEEK} (Now Wk $currentWeek)"
              },
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.82f)
            )
          }
          OutlinedButton(
            onClick = onConveneCongress,
            border = BorderStroke(1.dp, BurnishedAmber.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("convene_congress_button")
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = "Calibrate Rules Congress",
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (congressConvened) "Refresh" else "Convene",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          HeroKpiChip("ENACTED", "$enactedCount/$totalRules", TelemetryMint, Modifier.weight(1f))
          HeroKpiChip("OPEN CASES", "$openCasesCount", if (openCasesCount > 0) BurnishedAmber else TelemetryMint, Modifier.weight(1f))
          HeroKpiChip("APPROVAL", "$approval%", Color.White, Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun HeroKpiChip(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color.Black.copy(alpha = 0.28f),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp),
        color = Color.White.copy(alpha = 0.72f),
        maxLines = 1
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
        color = valueColor,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun SectionHeaderRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.padding(top = 4.dp)
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(AugustaEmerald.copy(alpha = 0.12f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = AugustaEmerald, modifier = Modifier.size(20.dp))
    }
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun RulePolicyCard(
  policy: RulePolicyState,
  treasury: Long,
  approval: Int,
  onLobbyBloc: (CongressBloc, CongressPushType) -> Unit,
  onCallVote: () -> Unit
) {
  var selectedBloc by remember(policy.id) { mutableStateOf(CongressBloc.PLAYERS) }
  val weighted = policy.weightedSupport
  val passing = weighted >= 50

  val scopeBg = when (policy.sport) {
    RuleSportScope.GOLF -> TelemetryMintSoft
    RuleSportScope.TENNIS -> WimbledonSoft
    RuleSportScope.BOTH -> ChampagneWash
  }
  val scopeFg = when (policy.sport) {
    RuleSportScope.GOLF -> AugustaEmerald
    RuleSportScope.TENNIS -> WimbledonPurple
    RuleSportScope.BOTH -> ChampionshipGold
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (policy.enacted) 1.5.dp else 1.dp,
      color = if (policy.enacted) TelemetryMint else MaterialTheme.colorScheme.outlineVariant
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rule_card_${policy.id.name.lowercase()}")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusPill(label = policy.sport.label.uppercase(), bg = scopeBg, fg = scopeFg)
            if (policy.enacted) {
              StatusPill(label = "ENACTED", bg = TelemetryMintSoft, fg = AugustaEmerald)
            } else if (policy.lastVotedYear > 0) {
              StatusPill(label = "DEFEATED S${policy.lastVotedYear}", bg = AlertSoft, fg = AlertCrimson)
            }
          }
          Text(
            text = policy.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = policy.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (passing) TelemetryMintSoft else ChampagneWash
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "$weighted%",
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = if (passing) AugustaEmerald else ChampionshipGold
            )
            Text(
              text = if (passing) "PASSES" else "NEEDS 50",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
              color = if (passing) AugustaEmerald else ChampionshipGold
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BlocSupportBar("Players (40%)", policy.playerBlocSupport, AugustaEmerald)
        BlocSupportBar("Clubs (30%)", policy.clubBlocSupport, ChampionshipGold)
        BlocSupportBar("Sponsors (30%)", policy.sponsorBlocSupport, WimbledonPurple)
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      Text(
        text = "LOBBY BLOC (+${GovernanceIntegrityEngine.LOBBY_BLOC_SWING} SUPPORT)",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        CongressBloc.entries.forEach { bloc ->
          FilterChip(
            selected = selectedBloc == bloc,
            onClick = { selectedBloc = bloc },
            label = { Text("${bloc.label} (${bloc.weightPct}%)", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AugustaEmerald.copy(alpha = 0.14f),
              selectedLabelColor = AugustaEmerald
            ),
            modifier = Modifier.testTag("bloc_chip_${policy.id.name.lowercase()}_${bloc.name.lowercase()}")
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = { onLobbyBloc(selectedBloc, CongressPushType.APPROVAL) },
          enabled = approval >= GovernanceIntegrityEngine.APPROVAL_PUSH_COST + 10,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("lobby_approval_${policy.id.name.lowercase()}")
        ) {
          Text("-5 Appr", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = { onLobbyBloc(selectedBloc, CongressPushType.TREASURY) },
          enabled = treasury >= GovernanceIntegrityEngine.TREASURY_LOBBY_COST,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("lobby_treasury_${policy.id.name.lowercase()}")
        ) {
          Text("-$2M", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        Button(
          onClick = onCallVote,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (passing) AugustaEmerald else ChampionshipGold
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1.2f)
            .testTag("call_vote_${policy.id.name.lowercase()}")
        ) {
          Icon(
            imageVector = Icons.Default.HowToVote,
            contentDescription = "Call floor vote on ${policy.title}",
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (policy.enacted) "Re-Vote" else "Call Vote",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
          )
        }
      }
    }
  }
}

@Composable
private fun BlocSupportBar(label: String, value: Int, color: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = "$value%",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onSurface
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth((value / 100f).coerceIn(0.03f, 1f))
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(color)
      )
    }
  }
}

@Composable
private fun IntegrityCaseCard(
  integrityCase: IntegrityCase,
  player: Player?,
  onRuling: (IntegrityRuling) -> Unit
) {
  val playerName = player?.name ?: integrityCase.playerId
  val evidenceColor = when {
    integrityCase.evidenceStrength >= 70 -> AlertCrimson
    integrityCase.evidenceStrength >= 45 -> ChampionshipGold
    else -> TelemetryMint
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, evidenceColor.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("integrity_case_${integrityCase.id}")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusPill(
              label = integrityCase.sport.label.uppercase(),
              bg = if (integrityCase.sport == SportType.GOLF) TelemetryMintSoft else WimbledonSoft,
              fg = if (integrityCase.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
            )
            StatusPill(
              label = integrityCase.category.label.uppercase(),
              bg = AlertSoft,
              fg = AlertCrimson
            )
          }
          Text(
            text = playerName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "Opened Wk ${integrityCase.week} • Proposed ${FinanceEngine.formatMoneyCompact(integrityCase.proposedFine)} fine or ${integrityCase.suspensionWeeks}-wk ban",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = "Integrity investigation",
          tint = evidenceColor,
          modifier = Modifier.size(22.dp)
        )
      }

      BlocSupportBar(
        label = "Evidence Strength",
        value = integrityCase.evidenceStrength,
        color = evidenceColor
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = { onRuling(IntegrityRuling.FINE) },
          colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("integrity_fine_${integrityCase.id}")
        ) {
          Text("Issue Fine", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        Button(
          onClick = { onRuling(IntegrityRuling.SUSPEND) },
          colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("integrity_suspend_${integrityCase.id}")
        ) {
          Text("Suspend", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = { onRuling(IntegrityRuling.DISMISS) },
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("integrity_dismiss_${integrityCase.id}")
        ) {
          Text("Dismiss", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun StatusPill(label: String, bg: Color, fg: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 7.dp, vertical = 3.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold
      ),
      color = fg,
      maxLines = 1
    )
  }
}
