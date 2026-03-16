package com.zhufucdev.me.aidl

import android.os.Parcel
import android.os.Parcelable
import com.zhufucdev.me.stub.CoordinateSystem
import com.zhufucdev.me.stub.Intermediate
import com.zhufucdev.me.stub.Point

data class IntermediateDto(
    val latitude: Double,
    val longitude: Double,
    val coordinateSystem: CoordinateSystem,
    val elapsed: Double,
    val progress: Float,
    val loopIndex: Int
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readDouble(),
        parcel.readDouble(),
        CoordinateSystem.valueOf(parcel.readString().orEmpty()),
        parcel.readDouble(),
        parcel.readFloat(),
        parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeDouble(latitude)
        parcel.writeDouble(longitude)
        parcel.writeString(coordinateSystem.name)
        parcel.writeDouble(elapsed)
        parcel.writeFloat(progress)
        parcel.writeInt(loopIndex)
    }

    override fun describeContents(): Int = 0

    fun toStub(): Intermediate =
        Intermediate(Point(latitude, longitude, coordinateSystem), elapsed, progress, loopIndex)

    companion object CREATOR : Parcelable.Creator<IntermediateDto> {
        override fun createFromParcel(parcel: Parcel): IntermediateDto = IntermediateDto(parcel)
        override fun newArray(size: Int): Array<IntermediateDto?> = arrayOfNulls(size)

        fun fromStub(intermediate: Intermediate): IntermediateDto =
            IntermediateDto(
                intermediate.location.latitude,
                intermediate.location.longitude,
                intermediate.location.coordinateSystem,
                intermediate.elapsed,
                intermediate.progress,
                intermediate.loopIndex
            )
    }
}