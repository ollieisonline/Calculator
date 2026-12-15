/*
 * Copyright 2014 A.C.R. Development
 */
package acr.browser.lightning.settings.screens

import acr.browser.lightning.R
import acr.browser.lightning.calculator.PinLock
import acr.browser.lightning.preference.UserPreferencesDataStore
import acr.browser.lightning.resources.ResourceProvider
import acr.browser.lightning.settings.framework.ClickableOnClick
import acr.browser.lightning.settings.framework.ClickableState
import acr.browser.lightning.settings.framework.SettingsBottomSheetInputState
import acr.browser.lightning.settings.framework.SettingsFrameworkState
import acr.browser.lightning.settings.framework.SettingsSnackBarState
import androidx.compose.ui.text.input.KeyboardType
import javax.inject.Inject

class DisguiseSettingsScreen @Inject constructor(
    private val resourceProvider: ResourceProvider,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) {
    fun createSettingsFrameworkState(): SettingsFrameworkState = SettingsFrameworkState(
        title = resourceProvider.stringResource(R.string.settings_disguise),
        content = listOf(
            ClickableState(
                title = resourceProvider.stringResource(R.string.disguise_change_pin),
                summary = { resourceProvider.stringResource(R.string.disguise_change_pin_summary) },
                onClick = ClickableOnClick.Input(
                    produceState = {
                        SettingsBottomSheetInputState(
                            title = resourceProvider.stringResource(R.string.disguise_change_pin),
                            subtitle = resourceProvider.stringResource(R.string.disguise_enter_current_pin),
                            hint = resourceProvider.stringResource(R.string.disguise_pin_hint),
                            keyboardType = KeyboardType.NumberPassword
                        )
                    },
                    onValueUpdated = { currentPin ->
                        if (!PinLock.isPinValid(currentPin, userPreferencesDataStore.disguisePinHash.get())) {
                            ClickableOnClick.Snackbar {
                                SettingsSnackBarState(
                                    resourceProvider.stringResource(R.string.disguise_pin_wrong)
                                )
                            }
                        } else {
                            ClickableOnClick.Input(
                                produceState = {
                                    SettingsBottomSheetInputState(
                                        title = resourceProvider.stringResource(R.string.disguise_change_pin),
                                        subtitle = resourceProvider.stringResource(R.string.disguise_enter_new_pin),
                                        hint = resourceProvider.stringResource(R.string.disguise_pin_hint),
                                        keyboardType = KeyboardType.NumberPassword
                                    )
                                },
                                onValueUpdated = { newPin ->
                                    if (newPin.length < MIN_PIN_LENGTH) {
                                        ClickableOnClick.Snackbar {
                                            SettingsSnackBarState(
                                                resourceProvider.stringResource(R.string.disguise_pin_too_short)
                                            )
                                        }
                                    } else {
                                        ClickableOnClick.Action {
                                            userPreferencesDataStore.disguisePinHash.set(PinLock.hash(newPin))
                                        }
                                    }
                                }
                            )
                        }
                    }
                )
            )
        )
    )

    private companion object {
        const val MIN_PIN_LENGTH = 4
    }
}
