package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object KauriIcons {
    fun byKey(key: String?): ImageVector = when (key) {
        "restaurant" -> Icons.Rounded.Restaurant
        "directions_car" -> Icons.Rounded.DirectionsCar
        "home" -> Icons.Rounded.Home
        "receipt_long" -> Icons.Rounded.ReceiptLong
        "local_hospital" -> Icons.Rounded.LocalHospital
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "sports_esports" -> Icons.Rounded.SportsEsports
        "subscriptions" -> Icons.Rounded.Subscriptions
        "group" -> Icons.Rounded.Group
        "school" -> Icons.Rounded.School
        "work" -> Icons.Rounded.Work
        "laptop" -> Icons.Rounded.Laptop
        "card_giftcard" -> Icons.Rounded.CardGiftcard
        "attach_money" -> Icons.Rounded.AttachMoney
        "payments" -> Icons.Rounded.Payments
        "phone_android" -> Icons.Rounded.PhoneAndroid
        "bolt" -> Icons.Rounded.Bolt
        "account_balance" -> Icons.Rounded.AccountBalance
        "credit_card" -> Icons.Rounded.CreditCard
        "savings" -> Icons.Rounded.Savings
        "shield" -> Icons.Rounded.Shield
        "flight" -> Icons.Rounded.Flight
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        else -> Icons.Rounded.Category
    }

    val categoryIconKeys = listOf(
        "restaurant", "directions_car", "home", "receipt_long",
        "local_hospital", "shopping_bag", "sports_esports", "subscriptions",
        "group", "school", "work", "laptop", "card_giftcard", "savings", "flight", "shield"
    )

    val presetColorHexes = listOf(
        0xFF1E6CE0L, 0xFF3B82F6L, 0xFF0EA5E9L, 0xFF38BDF8L,
        0xFF0D8A82L, 0xFF4F46E5L, 0xFF7C83E8L, 0xFF9C7CE8L,
        0xFFC8566DL, 0xFFC47D22L, 0xFF4B84A8L, 0xFF5B7596L
    )
}
