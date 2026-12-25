package com.nebulatech.lumi

import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nebulatech.lumi.analytics.AnalyticsConstants
import com.nebulatech.lumi.analytics.AnalyticsTracker
import com.nebulatech.lumi.analytics.LocalAnalyticsTracker
import com.nebulatech.lumi.analytics.TrackScreenView
import com.nebulatech.lumi.core.AppPreferences
import com.nebulatech.lumi.core.ThemeMode
import com.nebulatech.lumi.home.HomeRoute
import com.nebulatech.lumi.home.HomeScreenContainer
import com.nebulatech.lumi.onboarding.OnboardingRoot
import com.nebulatech.lumi.onboarding.OnboardingRoute
import com.nebulatech.lumi.security.BiometricAuthManager
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiTheme
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import org.koin.android.ext.android.inject
import org.koin.androidx.compose.koinViewModel

class MainActivity : FragmentActivity() {

    private val analyticsTracker: AnalyticsTracker by inject()
    private var isUnlocked by mutableStateOf(false)
    private var isBiometricPromptShowing = false

    companion object {
        private const val KEY_IS_UNLOCKED = "key_is_unlocked"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isUnlocked = savedInstanceState?.getBoolean(KEY_IS_UNLOCKED)
            ?: !BiometricAuthManager.isBiometricEnabled(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            val themeMode by AppPreferences.themeModeFlow.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            SideEffect {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            LumiTheme(darkTheme = isDarkTheme) {
                val c = LumiThemeDefaults.colors
                CompositionLocalProvider(LocalAnalyticsTracker provides analyticsTracker) {
                    val appVm: AppViewModel = koinViewModel()
                    val isExistingUser by appVm.isExistingUser.collectAsStateWithLifecycle()

                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { _ ->
                        // Notification permission granted/denied
                    }

                    LaunchedEffect(Unit) {
                        analyticsTracker.logBreadcrumb("MainActivity created")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    // Hold back NavHost until Room answers (usually < 50ms)
                    if (isExistingUser == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(c.background),
                        )
                        return@CompositionLocalProvider
                    }

                    if (!isUnlocked) {
                        TrackScreenView(AnalyticsConstants.Screens.BIOMETRIC_LOCK)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(c.background)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(c.roseTintMedium),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Text(
                                    text = "Lumi is Locked",
                                    fontFamily = LiterataFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.primary,
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Biometric authentication is required to access your cycle records.",
                                    fontFamily = ManropeFontFamily,
                                    fontSize = 14.sp,
                                    color = c.textMuted,
                                )

                                Spacer(modifier = Modifier.height(28.dp))

                                Button(
                                    onClick = {
                                        analyticsTracker.trackButtonClick(
                                            buttonName = AnalyticsConstants.Buttons.BIOMETRIC_UNLOCK,
                                            screenName = AnalyticsConstants.Screens.BIOMETRIC_LOCK,
                                        )
                                        triggerBiometricUnlock("success_manual_click")
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fingerprint,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "Unlock with Biometrics",
                                        fontFamily = ManropeFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                        return@CompositionLocalProvider
                    }

                    val navController = rememberNavController()
                    val startDestination: Any =
                        if (isExistingUser == true) HomeRoute else OnboardingRoute

                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable<OnboardingRoute> {
                            OnboardingRoot(
                                onNavigateBack = {
                                    analyticsTracker.trackButtonClick(
                                        buttonName = AnalyticsConstants.Buttons.ONBOARDING_BACK,
                                        screenName = AnalyticsConstants.Screens.ONBOARDING,
                                    )
                                    finish()
                                },
                                onNavigateNext = { _ ->
                                    analyticsTracker.trackButtonClick(
                                        buttonName = AnalyticsConstants.Buttons.ONBOARDING_COMPLETE,
                                        screenName = AnalyticsConstants.Screens.ONBOARDING,
                                    )
                                    navController.navigate(HomeRoute) {
                                        popUpTo<OnboardingRoute> { inclusive = true }
                                    }
                                },
                            )
                        }
                        composable<HomeRoute> {
                            HomeScreenContainer()
                        }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_IS_UNLOCKED, isUnlocked)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && BiometricAuthManager.isBiometricEnabled(this)) {
            isUnlocked = false
        }
    }

    override fun onResume() {
        super.onResume()
        if (BiometricAuthManager.isBiometricEnabled(this) && !isUnlocked && !isBiometricPromptShowing) {
            triggerBiometricUnlock("success_auto_prompt")
        }
    }

    private fun triggerBiometricUnlock(analyticsResult: String) {
        if (isBiometricPromptShowing) return
        isBiometricPromptShowing = true
        BiometricAuthManager.showBiometricPrompt(
            activity = this,
            title = "Unlock Lumi",
            subtitle = "Verify your biometric identity to access cycle records",
            onSuccess = {
                isBiometricPromptShowing = false
                analyticsTracker.trackEvent(
                    AnalyticsConstants.Events.BIOMETRIC_AUTH,
                    mapOf(AnalyticsConstants.Params.RESULT to analyticsResult),
                )
                isUnlocked = true
            },
            onError = {
                isBiometricPromptShowing = false
            },
        )
    }
}
