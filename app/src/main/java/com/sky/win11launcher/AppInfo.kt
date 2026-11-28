package com.sky.win11launcher

import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable,
    val isVirtualThisPc: Boolean = false
)
