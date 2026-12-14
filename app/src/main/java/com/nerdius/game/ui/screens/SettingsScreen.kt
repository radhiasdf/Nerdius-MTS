package com.nerdius.game.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.BuildConfig
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.data.model.UserSettings
import com.nerdius.game.ui.components.*

private val Cream = Color(0xFFFFF1D0)
private val PaperText = WebColors.ink
private val PaperMuted = Color(0xFF7A6248)

/**
 * Settings: profile name, music and sound effect volumes, reduce motion, and log out.
 * Sliders preview the new volume live and save when released.
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    accountEmail: String?,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val sound = LocalSound.current
    var name by remember { mutableStateOf(settings.playerName) }
    var music by remember { mutableFloatStateOf(settings.musicVolume) }
    var sfx by remember { mutableFloatStateOf(settings.sfxVolume) }

    fun preview(musicVolume: Float = music, sfxVolume: Float = sfx) =
        sound?.applySettings(sfxVolume, settings.sfxMuted, musicVolume, settings.musicMuted)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LibraryBackButton(onBack)
            TitlePill("Settings", 22.sp)
        }

        WoodSection("Adventurer") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val arch = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                Box(
                    Modifier
                        .size(54.dp, 64.dp)
                        .clip(arch)
                        .background(Color(0xFF2F1708))
                        .border(2.dp, Color(0xFFFFF8EA), arch),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AssetImage(GameArt.olanProfile, Modifier.fillMaxSize(1.12f).offset(y = 2.dp), ContentScale.Crop)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Name", style = gameText(13.sp, PaperMuted))
                    ParchmentField(name) { value ->
                        name = value.take(20)
                        if (name.isNotBlank()) onUpdate { it.copy(playerName = name.trim()) }
                    }
                }
            }
            Text(
                accountEmail?.let { "Signed in as $it" } ?: "Playing as a guest. Your progress is saved on this phone.",
                style = bodyText(13.sp, PaperMuted, FontWeight.Bold),
            )
        }

        WoodSection("Sound") {
            VolumeRow(
                label = "Music",
                muted = settings.musicMuted,
                value = music,
                onMutedChange = { off -> onUpdate { it.copy(musicMuted = off) } },
                onValueChange = { music = it; preview(musicVolume = it) },
                onValueChangeFinished = { onUpdate { it.copy(musicVolume = music) } },
            )
            Divider()
            VolumeRow(
                label = "Sound effects",
                muted = settings.sfxMuted,
                value = sfx,
                onMutedChange = { off -> onUpdate { it.copy(sfxMuted = off) } },
                onValueChange = { sfx = it; preview(sfxVolume = it) },
                onValueChangeFinished = {
                    onUpdate { it.copy(sfxVolume = sfx) }
                    sound?.play(Sfx.Ding)
                },
            )
        }

        WoodSection("Gameplay") {
            ToggleRow(
                label = "Reduce motion",
                description = "Skips the battle door transition and card flips.",
                checked = settings.reduceMotion,
                onCheckedChange = { on -> onUpdate { it.copy(reduceMotion = on) } },
            )
        }

        RedWoodButton(if (accountEmail != null) "Log out" else "Back to sign in", onSignOut)

        Text(
            "Nerdius v${BuildConfig.VERSION_NAME}",
            style = bodyText(12.sp, Cream.copy(alpha = 0.8f), FontWeight.Bold, textShadow()),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A wooden board with a hanging title and a parchment card inside. */
@Composable
private fun WoodSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Box(Modifier.matchParentSize()) {
            AssetImage(GameArt.woodPanel, Modifier.fillMaxSize(), ContentScale.FillBounds)
        }
        val paper = RoundedCornerShape(14.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 26.dp, bottom = 14.dp)
                .shadow(3.dp, paper)
                .clip(paper)
                .background(Color(0xFFFFF4DC))
                .border(2.dp, Color(0xFFC79A62), paper)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        TitlePill(title, 18.sp, Modifier.align(Alignment.TopCenter).offset(y = (-12).dp))
    }
}

@Composable
private fun ParchmentField(value: String, onValueChange: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = bodyText(17.sp, PaperText, FontWeight.ExtraBold),
        cursorBrush = SolidColor(PaperText),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.7f))
            .border(2.dp, Color(0xFFC79A62), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
private fun VolumeRow(
    label: String,
    muted: Boolean,
    value: Float,
    onMutedChange: (Boolean) -> Unit,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = gameText(18.sp, PaperText), modifier = Modifier.weight(1f))
            Text(
                if (muted) "Off" else "${(value * 100).toInt()}%",
                style = bodyText(14.sp, PaperMuted, FontWeight.ExtraBold),
                modifier = Modifier.padding(end = 10.dp),
            )
            WoodToggle(checked = !muted) { on -> onMutedChange(!on) }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            enabled = !muted,
            colors = SliderDefaults.colors(
                thumbColor = WebColors.gold,
                activeTrackColor = Color(0xFFE38D08),
                inactiveTrackColor = Color(0xFFD9C3A0),
                disabledThumbColor = Color(0xFFB8A88E),
                disabledActiveTrackColor = Color(0xFFC9B597),
                disabledInactiveTrackColor = Color(0xFFE5D6BC),
            ),
        )
    }
}

@Composable
private fun ToggleRow(label: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, style = gameText(18.sp, PaperText))
            Text(description, style = bodyText(13.sp, PaperMuted, FontWeight.Bold))
        }
        WoodToggle(checked, onCheckedChange)
    }
}

/** On/off switch drawn as a little wooden slot with a gold knob. */
@Composable
private fun WoodToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val track by animateColorAsState(if (checked) Color(0xFF5E9E3A) else Color(0xFF6B4A2E), label = "track")
    val knob by animateDpAsState(if (checked) 26.dp else 2.dp, label = "knob")
    Box(
        Modifier
            .size(56.dp, 32.dp)
            .pressable(pressedOffset = 0.dp, sound = Sfx.Pop) { onCheckedChange(!checked) }
            .clip(RoundedCornerShape(16.dp))
            .background(track)
            .border(2.dp, Color(0xFF3D1B01), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = knob)
                .size(26.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFE575), Color(0xFFE38D08))))
                .border(1.5.dp, Color(0xFF5A2C03), CircleShape)
        )
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFFE2C9A0)))
}

@Composable
private fun RedWoodButton(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .pressable(pressedOffset = 3.dp, onClick = onClick)
            .shadow(5.dp, shape)
            .clip(shape)
            .background(Color(0xFF4A0E0B))
            .padding(bottom = 5.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFFE0533F), Color(0xFFA32619))), shape)
            .border(2.dp, Color(0xFF4A0E0B), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = gameText(22.sp, Cream, textShadow(0.6f)))
    }
}
