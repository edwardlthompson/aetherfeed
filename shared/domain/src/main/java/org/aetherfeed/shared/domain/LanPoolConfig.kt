package org.aetherfeed.shared.domain

/** Configuration for LAN pool pairing (hub URL + passphrase). */
data class LanPoolConfig(
    val hubUrl: String = "",
    val passphrase: String = "",
)
