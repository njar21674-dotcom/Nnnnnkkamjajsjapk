package com.example.hardware

import android.content.Context
import android.hardware.ConsumerIrManager
import com.example.data.model.ConnectionProtocol
import com.example.data.model.IrCommandSpec
import com.example.data.model.IrProtocol
import com.example.data.model.TransmissionResult

class IrTransmitterManager(context: Context) {

    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean {
        return runCatching { irManager?.hasIrEmitter() == true }.getOrDefault(false)
    }

    fun getCarrierFrequencies(): List<IntRange> {
        return runCatching {
            irManager?.carrierFrequencies?.map { it.minFrequency..it.maxFrequency } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun transmit(spec: IrCommandSpec): TransmissionResult {
        if (!hasIrEmitter() || irManager == null) {
            return TransmissionResult.NoIrHardware
        }
        val pattern = spec.rawPattern ?: encodePattern(spec.protocol, spec.address, spec.code)
        return try {
            irManager.transmit(spec.protocol.carrierHz, pattern)
            TransmissionResult.Success(
                protocol = ConnectionProtocol.IR_BLASTER,
                detail = "IR ${spec.protocol.displayName} sent (0x${spec.code.toString(16).uppercase()})"
            )
        } catch (t: Throwable) {
            TransmissionResult.Failed(t.message ?: "Infrared transmission failed")
        }
    }

    companion object {
        fun encodePattern(protocol: IrProtocol, address: Int, command: Int): IntArray {
            return when (protocol) {
                IrProtocol.NEC -> encodeNec(address, command)
                IrProtocol.NECX2 -> encodeNecx2(address, command)
                IrProtocol.SONY_SIRC12 -> encodeSonySirc(address, command, bits = 12)
                IrProtocol.SONY_SIRC15 -> encodeSonySirc(address, command, bits = 15)
                IrProtocol.RC5 -> encodeRc5(address, command)
                IrProtocol.RC6 -> encodeRc5(address, command)
                IrProtocol.PANASONIC_KASEIKYO -> encodePanasonic(address, command)
                IrProtocol.RAW -> intArrayOf(9000, 4500, 560, 560, 560)
            }
        }

        fun encodeNec(address: Int, command: Int): IntArray {
            val pulses = ArrayList<Int>(68)
            pulses.add(9000)
            pulses.add(4500)
            val addrLow = address and 0xFF
            val addrInv = addrLow.inv() and 0xFF
            val cmdLow = command and 0xFF
            val cmdInv = cmdLow.inv() and 0xFF
            val frame = (addrLow) or (addrInv shl 8) or (cmdLow shl 16) or (cmdInv shl 24)
            for (bit in 0 until 32) {
                pulses.add(562)
                if (((frame ushr bit) and 1) == 1) {
                    pulses.add(1688)
                } else {
                    pulses.add(562)
                }
            }
            pulses.add(562)
            return pulses.toIntArray()
        }

        fun encodeNecx2(address: Int, command: Int): IntArray {
            val pulses = ArrayList<Int>(68)
            pulses.add(4500)
            pulses.add(4500)
            val addrLow = address and 0xFF
            val cmdLow = command and 0xFF
            val cmdInv = cmdLow.inv() and 0xFF
            val frame = (addrLow) or (addrLow shl 8) or (cmdLow shl 16) or (cmdInv shl 24)
            for (bit in 0 until 32) {
                pulses.add(560)
                if (((frame ushr bit) and 1) == 1) {
                    pulses.add(1690)
                } else {
                    pulses.add(560)
                }
            }
            pulses.add(560)
            return pulses.toIntArray()
        }

        fun encodeSonySirc(address: Int, command: Int, bits: Int): IntArray {
            val pulses = ArrayList<Int>(bits * 2 + 2)
            pulses.add(2400)
            pulses.add(600)
            val cmd7 = command and 0x7F
            val addrBits = bits - 7
            val addrMasked = address and ((1 shl addrBits) - 1)
            val frame = cmd7 or (addrMasked shl 7)
            for (bit in 0 until bits) {
                if (((frame ushr bit) and 1) == 1) {
                    pulses.add(1200)
                } else {
                    pulses.add(600)
                }
                pulses.add(600)
            }
            return pulses.toIntArray()
        }

        fun encodeRc5(address: Int, command: Int): IntArray {
            // 14-bit Manchester frame: S1(1), S2(1), Toggle(0), 5-bit addr, 6-bit cmd
            val frame = (1 shl 13) or (1 shl 12) or ((address and 0x1F) shl 6) or (command and 0x3F)
            val halfBits = ArrayList<Boolean>(28)
            for (bit in 13 downTo 0) {
                val isOne = ((frame ushr bit) and 1) == 1
                if (isOne) {
                    halfBits.add(false) // space
                    halfBits.add(true)  // mark
                } else {
                    halfBits.add(true)  // mark
                    halfBits.add(false) // space
                }
            }
            // Start with first mark
            val startIdx = halfBits.indexOf(true)
            val merged = ArrayList<Int>()
            var currentState = true
            var count = 0
            for (i in startIdx until halfBits.size) {
                if (halfBits[i] == currentState) {
                    count++
                } else {
                    merged.add(count * 889)
                    currentState = halfBits[i]
                    count = 1
                }
            }
            if (count > 0) merged.add(count * 889)
            if (merged.size % 2 == 0) merged.add(889)
            return merged.toIntArray()
        }

        fun encodePanasonic(address: Int, command: Int): IntArray {
            val pulses = ArrayList<Int>(100)
            pulses.add(3500)
            pulses.add(1750)
            val bytes = intArrayOf(
                0x02, 0x20,
                address and 0xFF,
                (address shr 8) and 0xFF,
                command and 0xFF,
                (0x02 xor 0x20 xor (address and 0xFF) xor (command and 0xFF)) and 0xFF
            )
            for (b in bytes) {
                for (bit in 0 until 8) {
                    pulses.add(432)
                    if (((b ushr bit) and 1) == 1) pulses.add(1300) else pulses.add(432)
                }
            }
            pulses.add(432)
            return pulses.toIntArray()
        }
    }
}
