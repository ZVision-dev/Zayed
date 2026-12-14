package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.ui.graphics.vector.ImageVector

enum class ExpenseCategory(
    val shortLabel: String,
    val fullLabel: String,
    val icon: ImageVector,
) {
    FOOD(
        shortLabel = "طعام",
        fullLabel = "طعام ومشروبات",
        icon = Icons.Outlined.Restaurant,
    ),
    COFFEE(
        shortLabel = "قهوة",
        fullLabel = "قهوة",
        icon = Icons.Outlined.LocalCafe,
    ),
    TRANSPORT(
        shortLabel = "مواصلات",
        fullLabel = "مواصلات",
        icon = Icons.Outlined.DirectionsCar,
    ),
    BILLS(
        shortLabel = "فواتير",
        fullLabel = "فواتير",
        icon = Icons.Outlined.ReceiptLong,
    ),
    SHOPPING(
        shortLabel = "تسوق",
        fullLabel = "تسوق ومشتريات",
        icon = Icons.Outlined.ShoppingBag,
    ),
    OTHER(
        shortLabel = "أخرى",
        fullLabel = "مصاريف أخرى",
        icon = Icons.Outlined.Category,
    );

    companion object {
        fun fromStored(value: String): ExpenseCategory {
            return entries.firstOrNull { it.name == value } ?: OTHER
        }
    }
}
