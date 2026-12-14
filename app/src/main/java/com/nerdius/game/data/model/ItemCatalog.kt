package com.nerdius.game.data.model

import kotlin.random.Random

enum class ItemSlot(val label: String) {
    Weapon("Weapon"),
    Armor("Armor"),
    Accessory("Accessory"),
    Potion("Potion");

    val isEquipment get() = this != Potion
}

enum class Rarity(val label: String, val weight: Int) {
    Common("Common", 60),
    Rare("Rare", 28),
    Epic("Epic", 10),
    Legendary("Legendary", 2),
}

data class GameItem(
    val name: String,
    val slot: ItemSlot,
    val rarity: Rarity,
    val art: String,
)

/** Every item that can be owned, summoned or equipped. Inventory entries refer to items by name. */
object ItemCatalog {
    private fun item(name: String, slot: ItemSlot, rarity: Rarity, file: String): GameItem {
        val folder = when (slot) {
            ItemSlot.Weapon -> "weapon"
            ItemSlot.Armor -> "armor"
            ItemSlot.Accessory -> "accessories"
            ItemSlot.Potion -> "potion"
        }
        return GameItem(name, slot, rarity, "items/$folder/$file.webp")
    }

    val all: List<GameItem> = listOf(
        item("Training Sword", ItemSlot.Weapon, Rarity.Common, "training-sword"),
        item("Quill Staff", ItemSlot.Weapon, Rarity.Common, "quill-staff"),
        item("Oak Tome", ItemSlot.Weapon, Rarity.Common, "oak-tome"),
        item("Scholar Sword", ItemSlot.Weapon, Rarity.Rare, "scholar-sword"),
        item("Orb Staff", ItemSlot.Weapon, Rarity.Rare, "orb-staff"),
        item("Flame Quill", ItemSlot.Weapon, Rarity.Epic, "flame-quill"),
        item("Crystal Staff", ItemSlot.Weapon, Rarity.Epic, "crystal-staff"),
        item("Astral Staff", ItemSlot.Weapon, Rarity.Legendary, "astral-staff"),

        item("Blue Mage Robe", ItemSlot.Armor, Rarity.Common, "blue-mage-robe"),
        item("Scholar Armor", ItemSlot.Armor, Rarity.Common, "scholar-armor"),
        item("Forest Mage Robe", ItemSlot.Armor, Rarity.Rare, "forest-mage-robe"),
        item("Ranger Armor", ItemSlot.Armor, Rarity.Rare, "ranger-armor"),
        item("Flame Mage Robe", ItemSlot.Armor, Rarity.Epic, "flame-mage-robe"),
        item("Shadow Armor", ItemSlot.Armor, Rarity.Epic, "shadow-armor"),
        item("Royal Armor", ItemSlot.Armor, Rarity.Legendary, "royal-armor"),
        item("Celestial Mage Robe", ItemSlot.Armor, Rarity.Legendary, "celestial-mage-robe"),

        item("Spectacles", ItemSlot.Accessory, Rarity.Common, "spectacles"),
        item("Scholar Ribbon", ItemSlot.Accessory, Rarity.Common, "scholar-ribbon"),
        item("Sapphire Ring", ItemSlot.Accessory, Rarity.Rare, "sapphire-ring"),
        item("Moon Bracelet", ItemSlot.Accessory, Rarity.Rare, "moon-bracelet"),
        item("Clock Amulet", ItemSlot.Accessory, Rarity.Epic, "clock-amulet"),
        item("Prism Pendant", ItemSlot.Accessory, Rarity.Epic, "prism-pendant"),
        item("Arcane Amulet", ItemSlot.Accessory, Rarity.Legendary, "arcane-amulet"),
        item("Star Gem", ItemSlot.Accessory, Rarity.Legendary, "star-gem"),

        item("HP Elixir", ItemSlot.Potion, Rarity.Common, "hp-elixir"),
        item("MP Elixir", ItemSlot.Potion, Rarity.Common, "mp-elixir"),
        item("Healing Pouch", ItemSlot.Potion, Rarity.Common, "healing-pouch"),
        item("Nature Elixir", ItemSlot.Potion, Rarity.Rare, "nature-elixir"),
        item("Mind Elixir", ItemSlot.Potion, Rarity.Rare, "mind-elixir"),
        item("Attack Elixir", ItemSlot.Potion, Rarity.Epic, "attack-elixir"),
        item("Gold Elixir", ItemSlot.Potion, Rarity.Epic, "gold-elixir"),
        item("Revival Elixir", ItemSlot.Potion, Rarity.Legendary, "revival-elixir"),
    )

    private val byName = all.associateBy { it.name }

    fun find(name: String): GameItem? = byName[name]

    /** Rolls one item: first a rarity by weight, then an item of that rarity. */
    fun roll(random: Random = Random.Default): GameItem {
        val total = Rarity.entries.sumOf { it.weight }
        var pick = random.nextInt(total)
        val rarity = Rarity.entries.first { r -> (pick < r.weight).also { if (!it) pick -= r.weight } }
        return all.filter { it.rarity == rarity }.random(random)
    }
}
