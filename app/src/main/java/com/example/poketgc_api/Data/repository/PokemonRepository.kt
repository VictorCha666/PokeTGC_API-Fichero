package com.example.poketgc_api.Data.repository

import com.example.poketgc_api.Data.model.PokeCard
import com.example.poketgc_api.Data.remote.TcgDexApi

class PokemonRepository(private val api: TcgDexApi) {
    suspend fun getAllCards(): List<PokeCard> {
        return api.getAllCard()
    }
}