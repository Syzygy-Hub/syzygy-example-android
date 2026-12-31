package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.display.SectionHeader
import com.syzygyhub.ui.android.components.inputs.CheckboxInput
import com.syzygyhub.ui.android.components.inputs.CurrencyInput
import com.syzygyhub.ui.android.components.inputs.CurrencyInputResult
import com.syzygyhub.ui.android.components.inputs.CurrencySymbolPosition
import com.syzygyhub.ui.android.components.inputs.DatePickerField
import com.syzygyhub.ui.android.components.inputs.Dropdown
import com.syzygyhub.ui.android.components.inputs.OTPInput
import com.syzygyhub.ui.android.components.inputs.PasswordStrength
import com.syzygyhub.ui.android.components.inputs.PasswordStrengthIndicator
import com.syzygyhub.ui.android.components.inputs.QuantityStepper
import com.syzygyhub.ui.android.components.inputs.RadioButtonInput
import com.syzygyhub.ui.android.components.inputs.SearchInput
import com.syzygyhub.ui.android.components.inputs.SecureInput
import com.syzygyhub.ui.android.components.inputs.SegmentedControl
import com.syzygyhub.ui.android.components.inputs.SliderInput
import com.syzygyhub.ui.android.components.inputs.TagInput
import com.syzygyhub.ui.android.components.inputs.TextArea
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.inputs.TimePickerField
import com.syzygyhub.ui.android.components.inputs.ToggleSwitch
import com.syzygyhub.ui.android.components.inputs.computePasswordStrength
import com.syzygyhub.ui.android.components.inputs.currencyFractionDigits
import com.syzygyhub.ui.android.components.inputs.parseCurrencyInput
import com.syzygyhub.ui.android.components.inputs.sanitizeOneTimeCode
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

private val Fruits = listOf("Apple", "Banana", "Cherry")
private val Wide = Modifier.fillMaxWidth()

@Composable
internal fun InputsContent() {
    ChoiceInputs()
    TextInputs()
    NumberInputs()
    CodeInputs()
}

@Composable
private fun ChoiceInputs() {
    var isOn by remember { mutableStateOf(false) }
    var isChecked by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf("Small") }
    var days by remember { mutableStateOf(setOf("Mon")) }
    var fruit by remember { mutableStateOf("Apple") }
    ToggleSwitch(label = "ToggleSwitch", checked = isOn, onCheckedChange = { isOn = it })
    ResultText(
        "Switch ${if (isOn) "on" else "off"}, box ${if (isChecked) "checked" else "empty"}, $size, $fruit, " +
            "days: ${days.joinToString()}",
    )
    CheckboxInput(label = "CheckboxInput", checked = isChecked, onCheckedChange = { isChecked = it })
    listOf("Small", "Large").forEach { option ->
        RadioButtonInput(label = "RadioButtonInput: $option", selected = size == option, onClick = { size = option })
    }
    SegmentedControl(
        options = listOf("Mon", "Tue", "Wed"),
        selections = days,
        onSelectionsChange = { days = it },
        optionTitle = { it },
        modifier = Wide,
    )
    Dropdown("Dropdown", fruit, Fruits, { fruit = it }, { it }, Wide)
    Dropdown("Dropdown with search", fruit, Fruits, { fruit = it }, { it }, Wide, searchable = true)
}

@Composable
private fun TextInputs() {
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("abc") }
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf(listOf("kotlin")) }
    val strength: PasswordStrength = computePasswordStrength(password)
    SectionHeader("Text")
    TextInput(
        label = "TextInput, 3 letters or more",
        value = name,
        onValueChange = { name = it },
        modifier = Wide,
        errorMessage = "Too short".takeIf { name.length in 1..2 },
        maxLength = 20,
    )
    TextArea("TextArea", note, { note = it }, Wide)
    SecureInput("SecureInput", password, { password = it }, Wide)
    PasswordStrengthIndicator(password, Wide)
    SearchInput(query, { query = it }, Wide, placeholder = "SearchInput", onSearchTextChanged = { searched = it })
    TagInput(tags, { tags = it }, Wide, label = "TagInput")
    ResultText(
        "Name: $name\nPassword: ${strength.label}\nSearched for: $searched\nTags: ${tags.joinToString()}",
    )
}

@Composable
private fun NumberInputs() {
    var volume by remember { mutableFloatStateOf(0.4f) }
    var quantity by remember { mutableIntStateOf(1) }
    var price by remember { mutableStateOf<Double?>(1234.5) }
    val typed: CurrencyInputResult = parseCurrencyInput("1,234.567", Locale.US)
    SectionHeader("Numbers")
    SliderInput("SliderInput", volume, { volume = it }, Wide)
    Text("QuantityStepper, 1 to 5")
    QuantityStepper(quantity, { quantity = it }, range = 1..5)
    CurrencyInput("CurrencyInput", price, { price = it }, Wide, locale = Locale.US)
    CurrencyInput(
        label = "CurrencyInput with the symbol after",
        value = price,
        onValueChange = { price = it },
        modifier = Wide,
        locale = Locale.GERMANY,
        symbolPosition = CurrencySymbolPosition.SUFFIX,
    )
    ResultText(
        "Volume ${(volume * 100).toInt()}%, quantity $quantity, price ${price ?: "none"}\n" +
            "Typing 1,234.567 gives ${typed.text}, as dollars have ${currencyFractionDigits(Locale.US)} decimals",
    )
}

@Composable
private fun CodeInputs() {
    var code by remember { mutableStateOf("") }
    var time by remember { mutableStateOf<LocalTime?>(LocalTime.of(9, 30)) }
    var date by remember { mutableStateOf<LocalDate?>(LocalDate.of(2026, 12, 30)) }
    SectionHeader("Codes, dates and times")
    OTPInput(code, { code = it })
    Choices("Paste \"12-34 56\"" to { code = sanitizeOneTimeCode("12-34 56") })
    TimePickerField("TimePickerField", time, { time = it }, Wide)
    DatePickerField("DatePickerField", date, { date = it }, Wide)
    ResultText("Code: ${code.ifEmpty { "empty" }}, time: $time, date: $date")
}
