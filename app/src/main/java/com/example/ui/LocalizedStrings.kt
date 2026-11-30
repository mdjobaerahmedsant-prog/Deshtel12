package com.example.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppStrings(val isBn: Boolean) {
    val appTitle = "DeshTel"
    val tabHome = if (isBn) "হোম" else "Home"
    val tabRecharge = if (isBn) "রিচার্জ" else "Recharge"
    val tabOffers = if (isBn) "অফার" else "Offers"
    val tabHistory = if (isBn) "লেনদেন" else "History"
    val tabAccount = if (isBn) "প্রোফাইল" else "Account"

    val tapForBalance = if (isBn) "ট্যাপ করে ব্যালেন্স দেখুন" else "Tap for Balance"
    val availableBalance = if (isBn) "বর্তমান ব্যালেন্স" else "Available Balance"
    val addMoney = if (isBn) "অ্যাড মানি" else "Add Money"
    val quickServices = if (isBn) "দ্রুত সেবা" else "Quick Services"
    val mobileRecharge = if (isBn) "মোবাইল রিচার্জ" else "Mobile Recharge"
    val drivePacks = if (isBn) "ড্রাইভ প্যাক" else "Drive Packs"
    val minuteCombo = if (isBn) "মিনিট ও কম্বো" else "Minute & Combo"
    val savedNumbers = if (isBn) "প্রিয় নম্বর" else "Saved Numbers"
    val allOperators = if (isBn) "সকল অপারেটর" else "All Operators"
    val featuredOffers = if (isBn) "সেরা ড্রাইভ অফার" else "Featured Drive Offers"
    val seeAll = if (isBn) "সব দেখুন" else "See All"
    val recentTransactions = if (isBn) "সাম্প্রতিক লেনদেন" else "Recent Transactions"
    val noTransactionsYet = if (isBn) "এখনো কোনো লেনদেন হয়নি" else "No transactions yet"
    val noTransactionsHint = if (isBn) "প্রথম মোবাইল রিচার্জ বা ড্রাইভ প্যাক কিনে শুরু করুন" else "Make your first recharge or drive pack purchase"
    val noSavedNumbers = if (isBn) "কোনো প্রিয় নম্বর সেভ করা নেই" else "No saved numbers yet"

    val promoHeadline = if (isBn) "মেগা ড্রাইভ ফেস্ট!" else "Mega Drive Fest!"
    val promoSubhead = if (isBn) "প্রতিটি ড্রাইভ ও রিচার্জে তাৎক্ষণিক ক্যাশব্যাক পান" else "Instant cashback on every Drive pack & mobile recharge"

    val enterPhoneNumber = if (isBn) "মোবাইল নম্বর লিখুন (১১ ডিজিট)" else "Mobile Number (11 digits)"
    val selectOperator = if (isBn) "অপারেটর নির্বাচন করুন" else "Select Operator"
    val simTypeLabel = if (isBn) "সিমের ধরন" else "SIM Type"
    val amountLabel = if (isBn) "রিচার্জের পরিমাণ (৳)" else "Amount (৳)"
    val instantCashback = if (isBn) "২% ইনস্ট্যান্ট ক্যাশব্যাক" else "2% Instant Cashback"
    val saveToFavorites = if (isBn) "প্রিয় নম্বরে সেভ করুন" else "Save to Favorites"
    val nicknameLabel = if (isBn) "নম্বরের নাম (যেমন: মা, অফিস)" else "Nickname (e.g. Mom, Office)"
    val rechargeNow = if (isBn) "এখনই রিচার্জ করুন" else "Recharge Now"
    val buyNow = if (isBn) "কিনুন" else "Buy Now"
    val confirmPurchase = if (isBn) "নিশ্চিত করুন" else "Confirm & Pay"
    val cancel = if (isBn) "বাতিল" else "Cancel"
    val close = if (isBn) "বন্ধ করুন" else "Close"
    val delete = if (isBn) "মুছুন" else "Delete"

    val searchOffersHint = if (isBn) "অফার বা জিবি খুঁজুন..." else "Search GB, min, or operator..."
    val searchHistoryHint = if (isBn) "নম্বর বা TrxID খুঁজুন..." else "Search number or TrxID..."
    val regularPrice = if (isBn) "নিয়মিত" else "Regular"
    val cashbackBadge = if (isBn) "ক্যাশব্যাক" else "Cashback"

    val receiptTitle = if (isBn) "লেনদেন সফল হয়েছে!" else "Transaction Successful!"
    val trxIdLabel = if (isBn) "ট্রানজেকশন আইডি" else "Transaction ID"
    val operatorLabel = if (isBn) "অপারেটর" else "Operator"
    val numberLabel = if (isBn) "নম্বর" else "Number"
    val totalAmountLabel = if (isBn) "মোট পরিমাণ" else "Amount"
    val cashbackEarnedLabel = if (isBn) "প্রাপ্ত ক্যাশব্যাক" else "Cashback Earned"
    val dateLabel = if (isBn) "তারিখ ও সময়" else "Date & Time"
    val statusSuccess = if (isBn) "সফল" else "Success"

    val addMoneyTitle = if (isBn) "ওয়ালেটে টাকা যোগ করুন" else "Add Money to Wallet"
    val addMoneySource = if (isBn) "পেমেন্ট মাধ্যম" else "Payment Source"
    val addMoneySubmit = if (isBn) "ব্যালেন্স যোগ করুন" else "Add to Wallet"

    val totalCashbackLabel = if (isBn) "মোট ক্যাশব্যাক" else "Total Cashback"
    val totalRechargedLabel = if (isBn) "মোট রিচার্জ" else "Total Spent"
    val languageSetting = if (isBn) "ভাষা / Language" else "Language / ভাষা"
    val darkModeSetting = if (isBn) "ডার্ক মোড" else "Dark Mode"
    val addNumberTitle = if (isBn) "নতুন প্রিয় নম্বর যোগ করুন" else "Add Favorite Number"
    val addNumberButton = if (isBn) "নম্বর সেভ করুন" else "Save Number"
    val signOutLabel = if (isBn) "সাইন আউট" else "Sign Out"
    val insufficientBalance = if (isBn) "আপনার ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই! অনুগ্রহ করে অ্যাড মানি করুন।" else "Insufficient wallet balance! Please add money first."
    val invalidPhone = if (isBn) "সঠিক ১১ ডিজিটের বাংলালিংক/জিপি/রবি/এয়ারটেল/টেলিটক নম্বর দিন (01...)" else "Enter a valid 11-digit BD mobile number starting with 01"
    val invalidAmount = if (isBn) "পরিমাণ ৳১০ থেকে ৳৫০,০০০ এর মধ্যে হতে হবে" else "Amount must be between ৳10 and ৳50,000"
}

fun formatTaka(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        maximumFractionDigits = 2
    }
    return "৳${formatter.format(amount)}"
}

fun formatTimestamp(date: Date?): String {
    if (date == null) return ""
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    return fmt.format(date)
}
