package com.weldrite.app.ui.screens.contact

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import com.weldrite.app.R
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.core.FieldError
import com.weldrite.app.core.Validation
import com.weldrite.app.data.preferences.Profile
import com.weldrite.app.data.repository.Inquiry
import com.weldrite.app.data.repository.InquiryChannel
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.data.repository.InquiryMessage
import com.weldrite.app.ui.components.FormDropdown
import com.weldrite.app.ui.components.FormTextField
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.Contact
import com.weldrite.content.model.IndianStates

enum class FormField(@StringRes val label: Int) {
    NAME(R.string.field_name),
    FIRST_NAME(R.string.field_first_name),
    LAST_NAME(R.string.field_last_name),
    COMPANY(R.string.field_company),
    PHONE(R.string.field_phone),
    EMAIL(R.string.field_email),
    ROLE(R.string.field_role),
    GSTIN(R.string.field_gstin),
    ADDRESS(R.string.field_address),
    CITY(R.string.field_city),
    STATE(R.string.field_state),
    PINCODE(R.string.field_pincode),
    MESSAGE(R.string.field_message),
}

/**
 * State for one inquiry form, owned by a ViewModel so it survives rotation. Errors appear once
 * the user has tried to submit, then update live as fields are corrected.
 */
@Stable
class InquiryFormState(val fields: List<FormField>, val required: Set<FormField>) {
    private val values = mutableStateMapOf<FormField, String>()
    private val errors = mutableStateMapOf<FormField, FieldError>()
    var attempted by mutableStateOf(false)
        private set
    var rememberDetails by mutableStateOf(true)

    fun value(field: FormField): String = values[field].orEmpty()

    fun error(field: FormField): FieldError? = if (attempted) errors[field] else null

    fun onChange(field: FormField, value: String) {
        values[field] = value
        validate(field)
    }

    /** Validates every field; returns true when the form can be sent. */
    fun validateAll(): Boolean {
        attempted = true
        fields.forEach(::validate)
        return fields.none { it in errors }
    }

    /** Fills empty fields from the saved profile. */
    fun prefill(profile: Profile) {
        val saved = mapOf(
            FormField.NAME to profile.name, FormField.COMPANY to profile.company, FormField.PHONE to profile.phone,
            FormField.EMAIL to profile.email, FormField.CITY to profile.city, FormField.STATE to profile.state,
            FormField.PINCODE to profile.pincode, FormField.ROLE to profile.role,
            FormField.FIRST_NAME to profile.name.substringBefore(' '),
            FormField.LAST_NAME to profile.name.substringAfter(' ', ""),
        )
        fields.forEach { field -> if (value(field).isBlank()) saved[field]?.takeIf { it.isNotBlank() }?.let { values[field] = it } }
        fields.forEach(::validate)
    }

    /** After sending: clear the message, keep the sender's details for the next inquiry. */
    fun reset() {
        values.remove(FormField.MESSAGE)
        attempted = false
        fields.forEach(::validate)
    }

    fun clearAll() {
        values.clear()
        attempted = false
        fields.forEach(::validate)
    }

    fun toInquiry(kind: InquiryKind, productSlug: String = "", productName: String = ""): Inquiry {
        val name = if (FormField.NAME in fields) value(FormField.NAME)
        else listOf(value(FormField.FIRST_NAME), value(FormField.LAST_NAME)).filter { it.isNotBlank() }.joinToString(" ")
        return Inquiry(
            kind = kind, name = name.trim(), phone = value(FormField.PHONE).trim(),
            company = value(FormField.COMPANY).trim(), email = value(FormField.EMAIL).trim(),
            city = value(FormField.CITY).trim(), state = value(FormField.STATE), pincode = value(FormField.PINCODE).trim(),
            role = value(FormField.ROLE), gstin = value(FormField.GSTIN).trim().uppercase(),
            address = value(FormField.ADDRESS).trim(), message = value(FormField.MESSAGE).trim(),
            productSlug = productSlug, productName = productName,
        )
    }

    fun toProfile(current: Profile): Profile {
        val inquiry = toInquiry(InquiryKind.CONTACT)
        return current.copy(
            name = inquiry.name.ifBlank { current.name }, company = inquiry.company.ifBlank { current.company },
            phone = inquiry.phone.ifBlank { current.phone }, email = inquiry.email.ifBlank { current.email },
            city = inquiry.city.ifBlank { current.city }, state = inquiry.state.ifBlank { current.state },
            pincode = inquiry.pincode.ifBlank { current.pincode }, role = inquiry.role.ifBlank { current.role },
        )
    }

    private fun validate(field: FormField) {
        val value = value(field)
        val isRequired = field in required
        val error = when (field) {
            FormField.NAME, FormField.FIRST_NAME, FormField.LAST_NAME ->
                if (value.isBlank() && !isRequired) null else Validation.name(value)
            FormField.PHONE -> if (value.isBlank() && !isRequired) null else Validation.phone(value)
            FormField.EMAIL -> Validation.email(value, isRequired)
            FormField.PINCODE -> Validation.pincode(value, isRequired)
            FormField.GSTIN -> Validation.gstin(value)
            FormField.MESSAGE -> Validation.text(value, isRequired, Validation.MESSAGE_MAX)
            FormField.ADDRESS -> Validation.text(value, isRequired, 300)
            else -> Validation.text(value, isRequired)
        }
        if (error == null) errors.remove(field) else errors[field] = error
    }
}

/** Renders the form's fields in order, with the right keyboard and validation for each. */
@Composable
fun InquiryFormFields(state: InquiryFormState, roles: List<String>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.fields.forEach { field ->
            val label = stringResource(field.label)
            val required = field in state.required
            when (field) {
                FormField.ROLE -> FormDropdown(
                    state.value(field), roles, { state.onChange(field, it) }, label,
                    error = state.error(field), required = required, modifier = Modifier.fillMaxWidth(),
                )
                FormField.STATE -> FormDropdown(
                    state.value(field), IndianStates.ALL, { state.onChange(field, it) }, label,
                    error = state.error(field), required = required, modifier = Modifier.fillMaxWidth(),
                )
                else -> FormTextField(
                    value = state.value(field),
                    onValueChange = { state.onChange(field, it) },
                    label = label,
                    error = state.error(field),
                    required = required,
                    keyboardType = when (field) {
                        FormField.PHONE -> KeyboardType.Phone
                        FormField.EMAIL -> KeyboardType.Email
                        FormField.PINCODE -> KeyboardType.Number
                        else -> KeyboardType.Text
                    },
                    capitalization = when (field) {
                        FormField.EMAIL -> KeyboardCapitalization.None
                        FormField.GSTIN -> KeyboardCapitalization.Characters
                        FormField.MESSAGE, FormField.ADDRESS -> KeyboardCapitalization.Sentences
                        else -> KeyboardCapitalization.Words
                    },
                    imeAction = if (field == FormField.MESSAGE) ImeAction.Default else ImeAction.Next,
                    singleLine = field != FormField.MESSAGE && field != FormField.ADDRESS,
                    minLines = if (field == FormField.MESSAGE) 4 else 1,
                    maxLength = when (field) {
                        FormField.PINCODE -> 6
                        FormField.GSTIN -> 15
                        FormField.PHONE -> 16
                        FormField.MESSAGE -> Validation.MESSAGE_MAX
                        else -> 120
                    },
                )
            }
        }
    }
}

/** "Remember my details" plus the WhatsApp and email send buttons. */
@Composable
fun SendInquiryActions(
    state: InquiryFormState,
    onSend: (InquiryChannel) -> Unit,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = state.rememberDetails, onCheckedChange = { state.rememberDetails = it })
            Text(
                stringResource(R.string.form_remember_details),
                style = MaterialTheme.typography.bodyMedium,
                color = if (onDark) Brand.Cream else MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onSend(InquiryChannel.WHATSAPP) },
                modifier = Modifier.weight(1f),
                colors = if (onDark) ButtonDefaults.buttonColors(containerColor = Brand.Navy, contentColor = Brand.Cream)
                else ButtonDefaults.buttonColors(),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.send_whatsapp))
            }
            OutlinedButton(
                onClick = { onSend(InquiryChannel.EMAIL) },
                modifier = Modifier.weight(1f),
                colors = if (onDark) ButtonDefaults.outlinedButtonColors(contentColor = Brand.Cream) else ButtonDefaults.outlinedButtonColors(),
            ) {
                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.send_email))
            }
        }
        Text(
            stringResource(R.string.form_send_note),
            style = MaterialTheme.typography.bodySmall,
            color = if (onDark) Brand.Cream.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

/**
 * Opens WhatsApp or email with the composed inquiry. Returns false when no app can send it, so
 * the caller can say so instead of silently losing the inquiry.
 */
@Composable
fun rememberInquirySender(contact: Contact): (Inquiry, InquiryChannel) -> Boolean {
    val context = LocalContext.current
    return { inquiry, channel ->
        when (channel) {
            InquiryChannel.WHATSAPP -> ExternalActions.whatsApp(context, contact.whatsapp, InquiryMessage.body(inquiry))
            InquiryChannel.EMAIL -> ExternalActions.email(
                context, contact.email, InquiryMessage.subject(inquiry), InquiryMessage.body(inquiry),
            )
        }
    }
}

/** After the user's app opened with the inquiry: keep it in history, remember details, clear. */
suspend fun com.weldrite.app.core.AppContainer.recordSent(
    form: InquiryFormState,
    inquiry: Inquiry,
    channel: InquiryChannel,
) {
    inquiries.record(inquiry, channel)
    if (form.rememberDetails) {
        val current = preferences.profile.first()
        preferences.saveProfile(form.toProfile(current))
    }
    form.reset()
}

/** Snackbar text after handing an inquiry to WhatsApp or email. */
@Composable
fun sentMessage(channel: InquiryChannel): String = stringResource(
    if (channel == InquiryChannel.WHATSAPP) R.string.inquiry_ready_whatsapp else R.string.inquiry_ready_email,
)
