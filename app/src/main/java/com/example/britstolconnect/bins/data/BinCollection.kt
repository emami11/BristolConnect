package com.example.britstolconnect.bins.data

import java.time.LocalDate

/** One scheduled pickup: which bin is collected on which date. */
data class BinCollection(
    val binType: BinType,
    val date: LocalDate
)