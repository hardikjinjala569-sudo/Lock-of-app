package com.example.system

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class LaunchResult {
    LAUNCHED_FREEFORM,
    LAUNCHED_ADJACENT,
    LAUNCHED_NORMAL,
    SPLIT_TRIGGERED,
    SPLIT_FALLBACK_ADJACENT,
    APP_NOT_FOUND
}

object AppLaunchHelper {

    fun launchAppNormal(context: Context, packageName: String): LaunchResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return LaunchResult.APP_NOT_FOUND
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            LaunchResult.LAUNCHED_NORMAL
        }.getOrElse { LaunchResult.APP_NOT_FOUND }
    }

    fun launchAppFloating(context: Context, packageName: String): LaunchResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return LaunchResult.APP_NOT_FOUND
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
        )

        val metrics = context.resources.displayMetrics
        val width = (metrics.widthPixels * 0.72f).toInt()
        val height = (metrics.heightPixels * 0.56f).toInt()
        val left = (metrics.widthPixels - width) / 2
        val top = (metrics.heightPixels - height) / 2
        val bounds = Rect(left, top, left + width, top + height)

        val options = ActivityOptions.makeBasic()
        options.setLaunchBounds(bounds)

        val freeformSet = runCatching {
            val method = ActivityOptions::class.java.getMethod(
                "setLaunchWindowingMode",
                Int::class.javaPrimitiveType
            )
            // WindowConfiguration.WINDOWING_MODE_FREEFORM == 5
            method.invoke(options, 5)
            true
        }.getOrDefault(false)

        return runCatching {
            context.startActivity(launchIntent, options.toBundle())
            if (freeformSet) LaunchResult.LAUNCHED_FREEFORM else LaunchResult.LAUNCHED_ADJACENT
        }.getOrElse {
            launchAppNormal(context, packageName)
        }
    }

    fun launchSplitScreenPair(
        context: Context,
        primaryPackage: String,
        secondaryPackage: String,
        onComplete: (LaunchResult) -> Unit = {}
    ) {
        val pm = context.packageManager
        val firstIntent = pm.getLaunchIntentForPackage(primaryPackage)
        val secondIntent = pm.getLaunchIntentForPackage(secondaryPackage)
        if (firstIntent == null || secondIntent == null) {
            onComplete(LaunchResult.APP_NOT_FOUND)
            return
        }

        firstIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        secondIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )

        val accessibility = OmniAccessibilityService.instance
        CoroutineScope(Dispatchers.Main).launch {
            runCatching { context.startActivity(firstIntent) }
            if (accessibility != null) {
                delay(380)
                val toggled = accessibility.triggerSplitScreen()
                delay(420)
                runCatching { context.startActivity(secondIntent) }
                onComplete(
                    if (toggled) LaunchResult.SPLIT_TRIGGERED else LaunchResult.SPLIT_FALLBACK_ADJACENT
                )
            } else {
                delay(280)
                runCatching { context.startActivity(secondIntent) }
                onComplete(LaunchResult.SPLIT_FALLBACK_ADJACENT)
            }
        }
    }
}
