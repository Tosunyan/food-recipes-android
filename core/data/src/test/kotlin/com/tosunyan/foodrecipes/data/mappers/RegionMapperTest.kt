package com.tosunyan.foodrecipes.data.mappers

import com.tosunyan.foodrecipes.model.RegionModel
import com.tosunyan.foodrecipes.network.data.RegionDto
import kotlin.test.Test
import kotlin.test.assertEquals

class RegionMapperTest {

    private val regionName = "British"
    private val otherRegionName = "Italian"

    @Test
    fun `toRegionModels drops repeated names and keeps the order`() {
        val regionDtos = listOf(regionName, otherRegionName, regionName).map { name ->
            RegionDto(strArea = name)
        }

        val regions = regionDtos.toRegionModels()

        assertEquals(listOf(RegionModel(regionName), RegionModel(otherRegionName)), regions)
    }
}
