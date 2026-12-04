package com.supremo.app.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.supremo.app.game.Board
import com.supremo.app.game.Position
import com.supremo.app.game.Rank
import com.supremo.app.game.Side
import com.supremo.app.ui.theme.DarkPalette
import com.supremo.app.ui.theme.LightPalette
import com.supremo.app.ui.theme.Palette
import com.supremo.app.ui.theme.SupremoTheme

@Composable
fun SupremoApp(vm: GameViewModel = viewModel()) {
    val p = if (vm.dark) DarkPalette else LightPalette
    SupremoTheme(dark = vm.dark) {
        SupremoScreen(vm, p)
    }
}

@Composable
fun SupremoScreen(vm: GameViewModel, p: Palette) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = vm::openGuide) {
                Text("Guide", color = p.maroon)
            }
            OutlinedButton(onClick = vm::toggleDark) {
                Text(if (vm.dark) "Light mode" else "Dark mode", color = p.maroon)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Supremo", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = p.maroon)
        Spacer(Modifier.height(8.dp))

        MessageBox(vm, p)

        Spacer(Modifier.height(8.dp))
        Text(
            "Level ${vm.level} · Wins ${vm.wins} · Losses ${vm.losses} · Best level ${vm.best}",
            fontSize = 13.sp,
            color = p.fg
        )
        Spacer(Modifier.height(10.dp))

        BoardView(vm, p)

        Spacer(Modifier.height(10.dp))
        if (vm.phase == Phase.SETUP) {
            SetupTray(vm, p)
        }

        Spacer(Modifier.height(40.dp))
        Button(
            onClick = vm::newSetup,
            colors = ButtonDefaults.buttonColors(containerColor = p.maroon, contentColor = Color.White)
        ) {
            Text("New game")
        }
    }

    if (vm.showGuide) {
        GuideDialog(vm, p)
    }
}

@Composable
private fun MessageBox(vm: GameViewModel, p: Palette) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.note)
            .then(if (vm.banner) Modifier.border(2.dp, p.maroon, shape) else Modifier)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            vm.message,
            color = p.fg,
            fontSize = if (vm.banner) 16.sp else 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BoardView(vm: GameViewModel, p: Palette) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseWidth by pulse.animateFloat(
        initialValue = 2f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "width"
    )
    val borderWidth = if (vm.phase == Phase.OVER) pulseWidth.dp else 2.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(Board.COLS.toFloat() / Board.ROWS)
            .border(borderWidth, p.maroon)
            .background(p.board)
    ) {
        for (row in 0 until Board.ROWS) {
            Row(modifier = Modifier.weight(1f)) {
                for (col in 0 until Board.COLS) {
                    Cell(vm, p, Position(col, row), Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun Cell(vm: GameViewModel, p: Palette, pos: Position, modifier: Modifier) {
    // Reading version here makes each cell redraw when the board changes.
    val piece = run {
        vm.version
        vm.game.board.pieceAt(pos)
    }

    val flashColor by animateColorAsState(
        targetValue = if (pos in vm.flashing) p.maroon.copy(alpha = 0.35f) else Color.Transparent,
        animationSpec = tween(250),
        label = "flash"
    )

    val scale = remember { Animatable(1f) }
    LaunchedEffect(vm.arrived) {
        if (vm.arrived == pos) {
            scale.snapTo(0.4f)
            scale.animateTo(1f, tween(300))
        }
    }

    val inSetupZone = vm.phase == Phase.SETUP && pos.row in Board.PLAYER_SETUP_ROWS
    val bg = when {
        pos == vm.selected -> p.sel
        inSetupZone -> p.setup
        else -> p.board
    }

    Box(
        modifier = modifier
            .background(bg)
            .background(flashColor)
            .border(0.5.dp, p.line)
            .clickable {
                if (vm.phase == Phase.SETUP) vm.tapSetup(pos) else vm.tapBoard(pos)
            },
        contentAlignment = Alignment.Center
    ) {
        if (piece != null) {
            val mine = piece.side == Side.PLAYER
            Box(
                modifier = Modifier
                    .fillMaxSize(0.85f)
                    .scale(scale.value)
                    .clip(CircleShape)
                    .background(if (mine) p.maroon else p.enemy),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (mine) piece.rank.short() else "?",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (pos in vm.legal) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.3f)
                    .clip(CircleShape)
                    .background(p.maroon.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
private fun SetupTray(vm: GameViewModel, p: Palette) {
    Text(
        "Pick a piece, then tap your side of the board. Tap a placed piece to take it back.",
        color = p.fg,
        textAlign = TextAlign.Center,
        fontSize = 13.sp
    )
    Spacer(Modifier.height(8.dp))

    Rank.entries.chunked(5).forEach { rowRanks ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            rowRanks.forEach { rank -> RankChip(vm, p, rank) }
        }
        Spacer(Modifier.height(6.dp))
    }

    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = vm::autoPlace) {
            Text("Auto place", color = p.maroon)
        }
        Button(
            onClick = vm::startGame,
            enabled = vm.remaining.values.sum() == 0,
            colors = ButtonDefaults.buttonColors(containerColor = p.maroon, contentColor = Color.White)
        ) {
            Text("Start game")
        }
    }
}

@Composable
private fun RankChip(vm: GameViewModel, p: Palette, rank: Rank) {
    val left = vm.remaining[rank] ?: 0
    val picked = vm.pickedRank == rank

    Button(
        onClick = { vm.pickRank(rank) },
        enabled = left > 0,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (picked) p.maroon else p.chip,
            contentColor = if (picked) Color.White else p.fg,
            disabledContainerColor = p.chip.copy(alpha = 0.4f),
            disabledContentColor = p.fg.copy(alpha = 0.4f)
        )
    ) {
        Text("${rank.short()} ×$left", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GuideDialog(vm: GameViewModel, p: Palette) {
    AlertDialog(
        onDismissRequest = vm::closeGuide,
        confirmButton = {
            TextButton(onClick = vm::closeGuide) {
                Text("Close", color = p.maroon)
            }
        },
        title = { Text("Guide: what beats what") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Any piece captures the Flag. The Flag can't attack. Equal ranks remove each other.",
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                vm.guideRows().forEach { (name, beats, beatenBy) ->
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
                            append("\nBeats: $beats\nBeaten by: $beatenBy")
                        },
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    )
}

private fun Rank.short(): String = when (this) {
    Rank.FLAG -> "F"
    Rank.SPY -> "Sp"
    Rank.PRIVATE -> "Pt"
    Rank.SERGEANT -> "Sg"
    Rank.LIEUTENANT_2 -> "2Lt"
    Rank.LIEUTENANT_1 -> "1Lt"
    Rank.CAPTAIN -> "Cp"
    Rank.MAJOR -> "Mj"
    Rank.LT_COLONEL -> "LtC"
    Rank.COLONEL -> "Col"
    Rank.GENERAL_1 -> "G1"
    Rank.GENERAL_2 -> "G2"
    Rank.GENERAL_3 -> "G3"
    Rank.GENERAL_4 -> "G4"
    Rank.GENERAL_5 -> "G5"
}