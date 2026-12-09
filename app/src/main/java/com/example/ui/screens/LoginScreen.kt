package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.YahidaBrandMark
import com.example.ui.components.YahidaPanel
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy750
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.YahidaTheme
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onLogin: (nis: String, pass: String) -> Unit,
    onRegister: (name: String, nis: String, kelas: String, pass: String, onSuccess: () -> Unit) -> Unit,
    onClearMessages: () -> Unit
) {
    var isLoginTab by rememberSaveable { mutableStateOf(true) }
    var name by rememberSaveable { mutableStateOf("") }
    var nis by rememberSaveable { mutableStateOf("") }
    var kelas by rememberSaveable { mutableStateOf("VIII") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var kelasMenuExpanded by remember { mutableStateOf(false) }
    var helpExpanded by rememberSaveable { mutableStateOf(false) }

    val yColors = YahidaTheme.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = yColors.gold,
        unfocusedBorderColor = yColors.line,
        focusedLabelColor = yColors.goldInk,
        cursorColor = yColors.goldInk
    )
    val bgGradient = remember {
        Brush.linearGradient(
            colors = listOf(Navy950, Navy750, Navy700.copy(alpha = 0.88f)),
            start = Offset(0f, 0f),
            end = Offset(1100f, 1800f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val c1 = Offset(size.width * 0.14f, size.height * 0.14f)
                    val c2 = Offset(size.width * 0.88f, size.height * 0.86f)
                    val r = 150.dp.toPx()
                    val s = 84.dp.toPx()
                    val stroke = Stroke(width = 1.2.dp.toPx())
                    val lineColor = Gold500.copy(alpha = 0.10f)
                    val b1 = Brush.radialGradient(
                        colors = listOf(Gold500.copy(alpha = 0.14f), Color.Transparent),
                        center = c1,
                        radius = r
                    )
                    val b2 = Brush.radialGradient(
                        colors = listOf(Gold500.copy(alpha = 0.14f), Color.Transparent),
                        center = c2,
                        radius = r
                    )
                    val boxSize = Size(s, s)
                    val tl1 = Offset(c1.x - s / 2, c1.y - s / 2)
                    val tl2 = Offset(c2.x - s / 2, c2.y - s / 2)
                    onDrawBehind {
                        drawCircle(brush = b1, radius = r, center = c1)
                        drawRect(color = lineColor, topLeft = tl1, size = boxSize, style = stroke)
                        rotate(45f, pivot = c1) {
                            drawRect(color = lineColor, topLeft = tl1, size = boxSize, style = stroke)
                        }
                        drawCircle(brush = b2, radius = r, center = c2)
                        drawRect(color = lineColor, topLeft = tl2, size = boxSize, style = stroke)
                        rotate(45f, pivot = c2) {
                            drawRect(color = lineColor, topLeft = tl2, size = boxSize, style = stroke)
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.34f)),
                tonalElevation = 3.dp
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Top gold accent rule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Gold500, Color.Transparent)
                            )
                        )
                )
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    YahidaBrandMark(size = 40.dp, fontSize = 22)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "YAHIDA",
                            fontFamily = NewsreaderFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = yColors.ink
                        )
                        Text(
                            text = "MTs Anwarul Hidayah",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = isLoginTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "loginHeading"
                ) { li ->
                    Column {
                        Text(
                            text = if (li) "Selamat datang" else "Buat akun siswa",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = yColors.ink
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (li) {
                                "Masuk untuk melanjutkan belajar dan mengajar."
                            } else {
                                "Isi data di bawah. Akun aktif setelah disetujui guru."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Mode Tabs
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = yColors.surfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(true to "Masuk", false to "Daftar siswa").forEach { (tabVal, label) ->
                            val selected = isLoginTab == tabVal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable {
                                        isLoginTab = tabVal
                                        onClearMessages()
                                    }
                                    .testTag(if (tabVal) "tab_login" else "tab_register")
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) yColors.ink else yColors.muted
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                AnimatedVisibility(visible = !isLoginTab) {
                    Column {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nama lengkap") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_input")
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }

                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it },
                    label = { Text(if (isLoginTab) "NIS atau nama pengguna" else "NIS") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_nis_input")
                )

                AnimatedVisibility(visible = !isLoginTab) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        ExposedDropdownMenuBox(
                            expanded = kelasMenuExpanded,
                            onExpandedChange = { kelasMenuExpanded = !kelasMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = kelas,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Kelas") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = kelasMenuExpanded)
                                },
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("register_kelas_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = kelasMenuExpanded,
                                onDismissRequest = { kelasMenuExpanded = false }
                            ) {
                                listOf("VII", "VIII", "IX").forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text("Kelas $item") },
                                        onClick = {
                                            kelas = item
                                            kelasMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Kata sandi") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("toggle_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                                tint = yColors.goldInk
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isLoginTab) {
                                onLogin(nis, password)
                            } else {
                                onRegister(name, nis, kelas, password) {
                                    isLoginTab = true
                                    password = ""
                                }
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_password_input")
                )

                val feedbackMsg = errorMessage ?: infoMessage
                if (!feedbackMsg.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = feedbackMsg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (errorMessage != null) yColors.crimson else yColors.emerald,
                        modifier = Modifier.testTag("auth_feedback_text")
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (isLoginTab) {
                            onLogin(nis, password)
                        } else {
                            onRegister(name, nis, kelas, password) {
                                isLoginTab = true
                                password = ""
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy900,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_submit_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Gold300
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = if (isLoginTab) "Masuk" else "Buat akun",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (isLoginTab) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = yColors.surfaceElevated,
                        border = BorderStroke(1.dp, yColors.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { helpExpanded = !helpExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Lupa kata sandi?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = yColors.ink
                                )
                                Icon(
                                    imageVector = if (helpExpanded) Icons.Rounded.Remove else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = yColors.goldInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AnimatedVisibility(
                                visible = helpExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    Text(
                                        text = "Siswa: minta guru mereset lewat menu Data Siswa.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Guru: hubungi admin sekolah untuk mereset.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = "© ${Calendar.getInstance().get(Calendar.YEAR)} MTs Anwarul Hidayah",
                    style = MaterialTheme.typography.labelSmall,
                    color = yColors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
    }
}

@Composable
fun ForcePasswordChangeScreen(
    isBusy: Boolean,
    onSubmit: (newPass: String, confirmPass: String) -> Unit,
    onLogout: () -> Unit
) {
    var nw by rememberSaveable { mutableStateOf("") }
    var nw2 by rememberSaveable { mutableStateOf("") }
    val yColors = YahidaTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        YahidaPanel(modifier = Modifier.widthIn(max = 460.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Ganti kata sandi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = yColors.ink
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Demi keamanan, buat kata sandi baru sebelum melanjutkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = yColors.muted
                )
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = nw,
                    onValueChange = { nw = it },
                    label = { Text("Kata sandi baru (min. 6)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_new_pass")
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nw2,
                    onValueChange = { nw2 = it },
                    label = { Text("Ulangi kata sandi baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_confirm_pass")
                )
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = yColors.line)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldPrimaryButton(
                        text = "Simpan dan lanjut",
                        enabled = !isBusy,
                        onClick = { onSubmit(nw, nw2) },
                        modifier = Modifier.weight(1f),
                        testTag = "force_save_pass_button"
                    )
                    SecondaryOutlineButton(
                        text = "Keluar",
                        onClick = onLogout,
                        testTag = "force_logout_button"
                    )
                }
            }
        }
    }
}
