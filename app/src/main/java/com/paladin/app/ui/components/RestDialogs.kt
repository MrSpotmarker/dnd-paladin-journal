package com.paladin.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.LayOnHandsGreen
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.SmiteBlue
import com.paladin.app.ui.theme.SpellSlotPurple
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@Composable
fun ShortRestDialog(
    remainingHitDice: Int,
    conMod: Int,
    onDismiss: () -> Unit,
    onConfirm: (diceSpent: Int, rolledHp: Int) -> Unit
) {
    var diceToSpend by remember { mutableIntStateOf(if (remainingHitDice > 0) 1 else 0) }
    var rolledHpText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Kurze Rast (Short Rest)",
                color = PaladinGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Verfügbare Trefferwürfel: $remainingHitDice d10",
                    fontSize = 14.sp,
                    color = TextPrimary
                )

                if (remainingHitDice > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Würfel verbrauchen: $diceToSpend", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { if (diceToSpend > 0) diceToSpend-- },
                                enabled = diceToSpend > 0,
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("-") }
                            FilledTonalButton(
                                onClick = { if (diceToSpend < remainingHitDice) diceToSpend++ },
                                enabled = diceToSpend < remainingHitDice,
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("+") }
                        }
                    }

                    // 🛡️ CON Bonus Info
                    val conSign = if (conMod >= 0) "+$conMod" else "$conMod"
                    val totalCon = diceToSpend * conMod
                    val totalConSign = if (totalCon >= 0) "+$totalCon" else "$totalCon"

                    Surface(
                        color = SurfaceCardHighlight.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("🛡️", fontSize = 16.sp)
                            Column {
                                Text(
                                    text = "Konstitutions-Bonus: $conSign HP pro Würfel",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaladinGold
                                )
                                if (diceToSpend > 0) {
                                    Text(
                                        text = "Formel am Tisch: $diceToSpend d10 $totalConSign HP",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (diceToSpend > 0) {
                        val avgHp = maxOf(1, diceToSpend * (6 + conMod))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = rolledHpText,
                                onValueChange = { input ->
                                    rolledHpText = input.filter { it.isDigit() }
                                },
                                label = { Text("Gewürfelte HP (inkl. CON)", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = { rolledHpText = avgHp.toString() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Schnitt ($avgHp)", fontSize = 11.sp)
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Keine Trefferwürfel mehr vorhanden (0 d10).",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }

                Surface(
                    color = SurfaceCardHighlight,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "✨ Kurze Rast:\nDu regenerierst automatisch 1 verbrauchte Channel Divinity Nutzung!",
                        color = SmiteBlue,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val healed = if (diceToSpend > 0) (rolledHpText.toIntOrNull() ?: 0).coerceAtLeast(0) else 0
                    onConfirm(diceToSpend, healed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = LayOnHandsGreen)
            ) {
                Text("Rast beenden")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", color = TextSecondary)
            }
        }
    )
}

@Composable
fun LongRestDialog(
    level: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val recoveredDice = kotlin.math.max(1, level / 2)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Lange Rast (Long Rest)",
                color = PaladinGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Eine 8-stündige Erholungsphase regeneriert:", fontSize = 14.sp, color = TextPrimary)
                Text(text = "✓ Hit Points vollständig auf Maximum geheilt", fontSize = 13.sp, color = LayOnHandsGreen)
                Text(text = "✓ Alle Zauberplätze (Spell Slots) wiederhergestellt", fontSize = 13.sp, color = SpellSlotPurple)
                Text(text = "✓ Handauflegen-Pool (Lay on Hands) voll aufgefüllt", fontSize = 13.sp, color = LayOnHandsGreen)
                Text(text = "✓ Channel Divinity Nutzungen voll aufgeladen", fontSize = 13.sp, color = SmiteBlue)
                Text(text = "✓ $recoveredDice Trefferwürfel (Hit Dice) regeneriert", fontSize = 13.sp, color = PaladinGold)
                Text(text = "✓ Heroische Inspiration regeneriert (Mensch: 1)", fontSize = 13.sp, color = PaladinGoldBright)
                Text(text = "✓ Temporary HP werden auf 0 gesetzt", fontSize = 13.sp, color = TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = PaladinGold, contentColor = DarkNavyBackground)
            ) {
                Text("Lange Rast ausführen", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", color = TextSecondary)
            }
        }
    )
}
