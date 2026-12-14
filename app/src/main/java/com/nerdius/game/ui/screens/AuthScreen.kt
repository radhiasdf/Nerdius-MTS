package com.nerdius.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.ui.components.*
import kotlinx.coroutines.launch

/** Plank positions on the sign art, as fractions of the 800x1000 image. */
private object SignLayout {
    const val ASPECT = 1000f / 800f
    const val CROP_TOP = 0.2f
    const val HEADER_TOP = 0.241f
    const val HEADER_BOTTOM = 0.319f
    const val HEADER_LEFT = 0.155f
    const val HEADER_RIGHT = 0.736f
    const val PLANK_LEFT = 0.269f
    const val PLANK_RIGHT = 0.750f
    const val PLANK_HEIGHT = 0.085f
    val PLANK_TOPS = listOf(0.355f, 0.466f, 0.576f, 0.686f, 0.796f)
}

private enum class AuthMode { SignIn, SignUp }

/**
 * Sign in / create account on wooden signs, or play as a guest.
 * Accounts live on this device; each account keeps its own save.
 */
@Composable
fun AuthScreen(
    onSignIn: suspend (email: String, password: String) -> String?,
    onSignUp: suspend (name: String, email: String, password: String, confirm: String) -> String?,
    onGuest: () -> Unit,
) {
    var mode by remember { mutableStateOf(AuthMode.SignIn) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    val sound = LocalSound.current

    fun submit() {
        if (busy) return
        focus.clearFocus()
        busy = true
        error = null
        scope.launch {
            error = if (mode == AuthMode.SignIn) onSignIn(email, password) else onSignUp(name, email, password, confirm)
            sound?.play(if (error == null) Sfx.Ding else Sfx.Wrong)
            busy = false
        }
    }

    fun switchMode(to: AuthMode) {
        mode = to
        error = null
        password = ""
        confirm = ""
    }

    Box(Modifier.fillMaxSize()) {
        AssetImage(GameArt.loginBackground, Modifier.fillMaxSize(), ContentScale.Crop)
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AssetImage(GameArt.title, Modifier.fillMaxWidth(0.72f).aspectRatio(640f / 382f))

            val signIn = mode == AuthMode.SignIn
            val fields: List<@Composable (Modifier) -> Unit> = if (signIn) listOf(
                { m -> PlankField(email, { email = it }, "Enter email here", m, KeyboardType.Email, ImeAction.Next) { focus.moveFocus(FocusDirection.Down) } },
                { m -> PlankField(password, { password = it }, "Enter password here", m, KeyboardType.Password, ImeAction.Done, true) { submit() } },
            ) else listOf(
                { m -> PlankField(name, { name = it }, "Your name", m, KeyboardType.Text, ImeAction.Next) { focus.moveFocus(FocusDirection.Down) } },
                { m -> PlankField(email, { email = it }, "Enter email here", m, KeyboardType.Email, ImeAction.Next) { focus.moveFocus(FocusDirection.Down) } },
                { m -> PlankField(password, { password = it }, "Password (6+ chars)", m, KeyboardType.Password, ImeAction.Next, true) { focus.moveFocus(FocusDirection.Down) } },
                { m -> PlankField(confirm, { confirm = it }, "Confirm password", m, KeyboardType.Password, ImeAction.Done, true) { submit() } },
            )

            SignBoard(
                art = if (signIn) GameArt.loginSigns else GameArt.signupSigns,
                header = if (signIn) "Sign in" else "Create account",
                fields = fields,
                actionLabel = when {
                    busy -> "..."
                    signIn -> "Log in"
                    else -> "Sign up"
                },
                onAction = ::submit,
            )

            error?.let {
                Text(
                    it,
                    style = bodyText(14.sp, Color(0xFFFFF1D0), FontWeight.ExtraBold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xDDA3261E))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            Column(
                Modifier.padding(top = 14.dp).fillMaxWidth(0.82f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoughWoodButton(if (signIn) "New here? Create an account" else "Have an account? Sign in") {
                    switchMode(if (signIn) AuthMode.SignUp else AuthMode.SignIn)
                }
                RoughWoodButton("Continue as guest", onClick = onGuest)
            }
        }
    }
}

@Composable
private fun SignBoard(
    art: String,
    header: String,
    fields: List<@Composable (Modifier) -> Unit>,
    actionLabel: String,
    onAction: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // The art has empty margins, so draw it 30% wider than the screen (centred) to fill the width.
        val w = maxWidth * 1.3f
        val fullH = w * SignLayout.ASPECT
        val lastPlankBottom = SignLayout.PLANK_TOPS[fields.size] + SignLayout.PLANK_HEIGHT
        val visible = lastPlankBottom + 0.03f - SignLayout.CROP_TOP
        fun y(frac: Float): Dp = fullH * (frac - SignLayout.CROP_TOP)

        Box(
            Modifier
                .requiredWidth(w)
                .height(fullH * visible)
                .clipToBounds()
        ) {
            AssetImage(
                art,
                // Draw the full image at its natural size, shifted up by the crop; the box clips the rest.
                Modifier.layout { measurable, _ ->
                    val width = w.roundToPx()
                    val height = fullH.roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(width, (fullH * visible).roundToPx()) {
                        placeable.place(0, -(fullH * SignLayout.CROP_TOP).roundToPx())
                    }
                },
                ContentScale.FillBounds,
            )
            // Header text on the crossbar
            Box(
                Modifier
                    .offset(x = w * SignLayout.HEADER_LEFT, y = y(SignLayout.HEADER_TOP))
                    .size(w * (SignLayout.HEADER_RIGHT - SignLayout.HEADER_LEFT), fullH * (SignLayout.HEADER_BOTTOM - SignLayout.HEADER_TOP)),
                contentAlignment = Alignment.Center,
            ) {
                Text(header, style = gameText(26.sp, Color(0xFFFFF4DE), textShadow(0.9f, 3f)))
            }
            val plankModifier = { i: Int ->
                Modifier
                    .offset(x = w * SignLayout.PLANK_LEFT, y = y(SignLayout.PLANK_TOPS[i]))
                    .size(w * (SignLayout.PLANK_RIGHT - SignLayout.PLANK_LEFT), fullH * SignLayout.PLANK_HEIGHT)
            }
            fields.forEachIndexed { i, field -> field(plankModifier(i)) }
            // The last plank is the action button
            Box(
                plankModifier(fields.size).pressable(pressedOffset = 2.dp, sound = Sfx.Chain, onClick = onAction),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionLabel, style = gameText(24.sp, Color(0xFFFFF4DE), textShadow(0.9f, 3f)))
            }
        }
    }
}

@Composable
private fun PlankField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    secret: Boolean = false,
    onIme: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val textStyle = gameText(17.sp, Color(0xFFFFF4DE), textShadow(0.9f, 3f)).copy(textAlign = TextAlign.Center)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (focused) {
            // Glowing outline on the plank being typed into
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .border(2.dp, Color(0xCCFFE9A8), RoundedCornerShape(12.dp))
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(Color(0xFFFFF4DE)),
            interactionSource = interaction,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onNext = { onIme() }, onDone = { onIme() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) Text(placeholder, style = textStyle.copy(color = Color(0xFFFFE6C2)), maxLines = 1)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun RoughWoodButton(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .pressable(pressedOffset = 2.dp, onClick = onClick)
            .clip(shape)
            .background(Color(0xFF2E1505))
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 4.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFFD9852F), Color(0xFFB0611C), Color(0xFF8E4A12))), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = gameText(17.sp, Color(0xFFFFF4DE), textShadow(0.9f, 3f)), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}
