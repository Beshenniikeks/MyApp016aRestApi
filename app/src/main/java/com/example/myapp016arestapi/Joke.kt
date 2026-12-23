package com.example.myapp016arestapi

// Jeden vtip z API – názvy odpovídají polím v JSON odpovědi
data class Joke(
    val setup: String,
    val delivery: String
)
