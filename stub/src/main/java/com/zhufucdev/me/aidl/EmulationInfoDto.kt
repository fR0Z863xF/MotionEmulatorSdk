package com.zhufucdev.me.aidl

import android.os.Parcel
import android.os.Parcelable
import com.zhufucdev.me.stub.EmulationInfo

data class EmulationInfoDto(
    val duration: Double,
    val length: Double,
    val owner: String
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readDouble(),
        parcel.readDouble(),
        parcel.readString().orEmpty()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeDouble(duration)
        parcel.writeDouble(length)
        parcel.writeString(owner)
    }

    override fun describeContents(): Int = 0

    fun toStub(): EmulationInfo = EmulationInfo(duration, length, owner)

    companion object CREATOR : Parcelable.Creator<EmulationInfoDto> {
        override fun createFromParcel(parcel: Parcel): EmulationInfoDto = EmulationInfoDto(parcel)
        override fun newArray(size: Int): Array<EmulationInfoDto?> = arrayOfNulls(size)

        fun fromStub(info: EmulationInfo): EmulationInfoDto =
            EmulationInfoDto(info.duration, info.length, info.owner)
    }
}