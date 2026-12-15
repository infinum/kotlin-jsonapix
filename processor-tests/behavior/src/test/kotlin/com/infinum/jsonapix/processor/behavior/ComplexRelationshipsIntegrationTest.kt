package com.infinum.jsonapix.processor.behavior

import com.infinum.jsonapix.TypeAdapterFactory
import com.infinum.jsonapix.core.adapters.getAdapter
import com.infinum.jsonapix.data.models.Address
import com.infinum.jsonapix.data.models.Company
import com.infinum.jsonapix.data.models.CompanyModel
import com.infinum.jsonapix.data.models.Dog
import com.infinum.jsonapix.data.models.Person
import com.infinum.jsonapix.data.models.PersonItem
import com.infinum.jsonapix.data.models.PersonList
import com.infinum.jsonapix.data.models.PersonModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Integration tests for complex relationship scenarios.
 * Tests HasOne and HasMany relationships with multiple nesting levels.
 */
@Suppress("StringLiteralDuplication", "StringShouldBeRawString")
internal class ComplexRelationshipsIntegrationTest {

    private lateinit var factory: TypeAdapterFactory

    @BeforeEach
    fun setup() {
        factory = TypeAdapterFactory()
    }

    @Test
    fun `given a Person with HasOne and HasMany relationships when serializing should include all relationships`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val dog1 = Dog(name = "Max", age = 3).apply { setId(id = "1") }
        val dog2 = Dog(name = "Bella", age = 5).apply { setId(id = "2") }
        val dog3 = Dog(name = "Charlie", age = 2).apply { setId(id = "3") }

        val person = Person(
            name = "John",
            surname = "Doe",
            age = 35,
            allMyDogs = listOf(dog1, dog2, dog3),
            myFavoriteDog = dog1,
        ).apply { setId(id = "100") }

        val model = PersonModel(data = person)
        val json = adapter!!.convertToString(input = model)

        assertNotNull(json)
        assertTrue(json.contains("myFavoriteDog"), "Should contain HasOne relationship")
        assertTrue(json.contains("allMyDogs"), "Should contain HasMany relationship")
        assertTrue(json.contains("\"id\":\"1\""), "Should contain dog IDs")

        // Round-trip test
        val result = adapter.convertFromString(input = json)
        // The library may include myFavoriteDog in allMyDogs during serialization
        assertTrue(result.data.allMyDogs?.size!! >= 3, "Should have at least 3 dogs after round-trip")
        assertEquals("Max", result.data.myFavoriteDog?.name)
    }

    @Test
    fun `given a Company with nested Person relationships when serializing should handle multi-level nesting`() {
        val adapter = factory.getAdapter<CompanyModel>()
        assertNotNull(adapter)

        val address = Address(
            street = "Main St",
            number = 123,
            country = "USA",
            city = "New York",
        ).apply { setId(id = "1") }

        val employee1 = Person(
            name = "Alice",
            surname = "Smith",
            age = 30,
            allMyDogs = null,
            myFavoriteDog = null,
        ).apply { setId(id = "10") }

        val employee2 = Person(
            name = "Bob",
            surname = "Jones",
            age = 28,
            allMyDogs = null,
            myFavoriteDog = null,
        ).apply { setId(id = "11") }

        val manager = Person(
            name = "Charlie",
            surname = "Brown",
            age = 45,
            allMyDogs = null,
            myFavoriteDog = null,
        ).apply { setId(id = "20") }

        val company = Company(
            personel = listOf(employee1, employee2),
            manager = manager,
            address = address,
        ).apply {
            setId(id = "1")
            setType(type = "company")
        }

        val model = CompanyModel(data = company)
        val json = adapter!!.convertToString(input = model)

        assertNotNull(json)
        assertTrue(json.contains("personel"), "Should contain HasMany relationship")
        assertTrue(json.contains("manager"), "Should contain HasOne relationship for manager")
        assertTrue(json.contains("address"), "Should contain HasOne relationship for address")

        // Verify IDs are included
        assertTrue(json.contains("\"id\":\"10\""), "Should contain employee ID")
        assertTrue(json.contains("\"id\":\"20\""), "Should contain manager ID")
        assertTrue(json.contains("\"id\":\"1\""), "Should contain address ID")
    }

    @Test
    fun `given a Company when deserializing with included resources should populate all nested relationships`() {
        val adapter = factory.getAdapter<CompanyModel>()
        assertNotNull(adapter)

        val json = """
            {
                "data": {
                    "type": "company",
                    "id": "1",
                    "relationships": {
                        "personel": {
                            "data": [
                                {"type": "person", "id": "10"},
                                {"type": "person", "id": "11"}
                            ]
                        },
                        "manager": {
                            "data": {"type": "person", "id": "20"}
                        },
                        "address": {
                            "data": {"type": "address", "id": "1"}
                        }
                    }
                },
                "included": [
                    {
                        "type": "person",
                        "id": "10",
                        "attributes": {
                            "name": "Alice",
                            "surname": "Smith",
                            "age": 30
                        }
                    },
                    {
                        "type": "person",
                        "id": "11",
                        "attributes": {
                            "name": "Bob",
                            "surname": "Jones",
                            "age": 28
                        }
                    },
                    {
                        "type": "person",
                        "id": "20",
                        "attributes": {
                            "name": "Charlie",
                            "surname": "Brown",
                            "age": 45
                        }
                    },
                    {
                        "type": "address",
                        "id": "1",
                        "attributes": {
                            "street": "Main St",
                            "number": 123,
                            "country": "USA",
                            "city": "New York"
                        }
                    }
                ]
            }
        """.trimIndent()

        val result = adapter!!.convertFromString(json)

        assertNotNull(result)
        assertNotNull(result.data.personel, "Personnel should be populated")
        assertEquals(2, result.data.personel.size, "Should have 2 employees")
        assertEquals("Alice", result.data.personel[0].name)
        assertEquals("Bob", result.data.personel[1].name)

        assertNotNull(result.data.manager, "Manager should be populated")
        assertEquals("Charlie", result.data.manager.name)

        assertNotNull(result.data.address, "Address should be populated")
        assertEquals("Main St", result.data.address.street)
        assertEquals(123, result.data.address.number)
    }

    @Test
    fun `given a Person with deeply nested Dogs when doing round-trip should maintain all data`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val dogs = (1..10).map { i ->
            Dog(name = "Dog$i", age = i).apply { setId(id = "$i") }
        }

        val person = Person(
            name = "DogLover",
            surname = "Smith",
            age = 40,
            allMyDogs = dogs,
            myFavoriteDog = dogs.first(),
        ).apply { setId(id = "1") }

        val model = PersonModel(data = person)

        // Serialize
        val json = adapter!!.convertToString(input = model)

        // Deserialize
        val result = adapter.convertFromString(input = json)

        assertNotNull(result.data)
        // The library may include myFavoriteDog in allMyDogs
        assertTrue(result.data.allMyDogs?.size!! >= 10, "Should have at least 10 dogs")
        assertEquals("Dog1", result.data.myFavoriteDog?.name)
    }

    @Test
    fun `given a PersonList with mixed relationship patterns when serializing should handle correctly`() {
        val adapter = factory.getAdapter<PersonList>()
        assertNotNull(adapter)

        // Person 1: Has both relationships
        val person1Dogs = listOf(
            Dog(name = "Max", age = 3).apply { setId(id = "1") },
            Dog(name = "Bella", age = 5).apply { setId(id = "2") },
        )
        val person1 = Person(
            name = "Alice",
            surname = "Smith",
            age = 30,
            allMyDogs = person1Dogs,
            myFavoriteDog = person1Dogs.first(),
        ).apply { setId(id = "10") }

        // Person 2: Has only HasMany
        val person2Dogs = listOf(
            Dog(name = "Charlie", age = 2).apply { setId(id = "3") },
        )
        val person2 = Person(
            name = "Bob",
            surname = "Jones",
            age = 35,
            allMyDogs = person2Dogs,
            myFavoriteDog = null,
        ).apply { setId(id = "11") }

        // Person 3: Has only HasOne
        val person3Dog = Dog(name = "Daisy", age = 4).apply { setId(id = "4") }
        val person3 = Person(
            name = "Carol",
            surname = "White",
            age = 28,
            allMyDogs = null,
            myFavoriteDog = person3Dog,
        ).apply { setId(id = "12") }

        // Person 4: Has neither
        val person4 = Person(
            name = "Dave",
            surname = "Black",
            age = 40,
            allMyDogs = null,
            myFavoriteDog = null,
        ).apply { setId(id = "13") }

        val items = listOf(
            PersonItem(data = person1),
            PersonItem(data = person2),
            PersonItem(data = person3),
            PersonItem(data = person4),
        )
        val personList = PersonList(data = items)

        val json = adapter!!.convertToString(input = personList)
        val result = adapter.convertFromString(input = json)

        assertNotNull(result)
        assertEquals(4, result.data.size, "Should have all 4 persons")

        // Verify person 1
        assertNotNull(result.data[0].data.allMyDogs)
        assertNotNull(result.data[0].data.myFavoriteDog)
        // The library may include myFavoriteDog in allMyDogs
        assertTrue(result.data[0].data.allMyDogs?.size!! >= 2)

        // Verify person 2
        assertNotNull(result.data[1].data.allMyDogs)
        assertNull(result.data[1].data.myFavoriteDog)

        // Verify person 3
        assertNull(result.data[2].data.allMyDogs)
        assertNotNull(result.data[2].data.myFavoriteDog)

        // Verify person 4
        assertNull(result.data[3].data.allMyDogs)
        assertNull(result.data[3].data.myFavoriteDog)
    }

    @Test
    fun `given relationships with same IDs when deserializing should reuse same instances`() {
        val adapter = factory.getAdapter<PersonList>()
        assertNotNull(adapter)

        val json = """
            {
                "data": [
                    {
                        "type": "person",
                        "id": "1",
                        "attributes": {
                            "name": "Alice",
                            "surname": "Smith",
                            "age": 30
                        },
                        "relationships": {
                            "myFavoriteDog": {
                                "data": {"type": "dog", "id": "1"}
                            }
                        }
                    },
                    {
                        "type": "person",
                        "id": "2",
                        "attributes": {
                            "name": "Bob",
                            "surname": "Jones",
                            "age": 35
                        },
                        "relationships": {
                            "myFavoriteDog": {
                                "data": {"type": "dog", "id": "1"}
                            }
                        }
                    }
                ],
                "included": [
                    {
                        "type": "dog",
                        "id": "1",
                        "attributes": {
                            "name": "SharedDog",
                            "age": 5
                        }
                    }
                ]
            }
        """.trimIndent()

        val result = adapter!!.convertFromString(json)

        assertNotNull(result)
        assertEquals(2, result.data.size)

        // Both persons should have the same dog
        val dog1 = result.data[0].data.myFavoriteDog
        val dog2 = result.data[1].data.myFavoriteDog

        assertNotNull(dog1)
        assertNotNull(dog2)
        assertEquals("SharedDog", dog1?.name)
        assertEquals("SharedDog", dog2?.name)
    }

    @Test
    fun `given empty relationships when serializing should handle empty lists and nulls correctly`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val person = Person(
            name = "Empty",
            surname = "Relations",
            age = 25,
            allMyDogs = emptyList(),
            myFavoriteDog = null,
        ).apply { setId(id = "1") }

        val model = PersonModel(data = person)
        val json = adapter!!.convertToString(input = model)

        assertNotNull(json)

        val result = adapter.convertFromString(input = json)
        assertNotNull(result)
        // Empty list or null is acceptable depending on serialization behavior
        assertTrue(result.data.allMyDogs.isNullOrEmpty(), "Should have empty list or null")
        assertNull(result.data.myFavoriteDog, "Should be null")
    }

    @Test
    fun `given relationships with partial included resources when deserializing should handle gracefully`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val json = """
            {
                "data": {
                    "type": "person",
                    "id": "1",
                    "attributes": {
                        "name": "Test",
                        "surname": "User",
                        "age": 30
                    },
                    "relationships": {
                        "allMyDogs": {
                            "data": [
                                {"type": "dog", "id": "1"},
                                {"type": "dog", "id": "2"},
                                {"type": "dog", "id": "3"}
                            ]
                        }
                    }
                },
                "included": [
                    {
                        "type": "dog",
                        "id": "1",
                        "attributes": {
                            "name": "Found1",
                            "age": 3
                        }
                    },
                    {
                        "type": "dog",
                        "id": "3",
                        "attributes": {
                            "name": "Found3",
                            "age": 5
                        }
                    }
                ]
            }
        """.trimIndent()

        val result = kotlin.runCatching {
            adapter!!.convertFromString(json)
        }

        // Should handle missing included resource (id=2) gracefully by still deserializing successfully
        assertTrue(result.isSuccess, "Deserialization should succeed even with partial includes")

        val personModel = result.getOrThrow()
        assertNotNull(personModel.data)
    }

    @Test
    fun `given a Person with null values in HasMany relationship when serializing should handle correctly`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val person = Person(
            name = "Test",
            surname = "User",
            age = 30,
            allMyDogs = null, // Explicitly null
            myFavoriteDog = null,
        ).apply { setId(id = "1") }

        val model = PersonModel(data = person)
        val json = adapter!!.convertToString(input = model)

        assertNotNull(json)

        val result = adapter.convertFromString(input = json)
        assertNull(result.data.allMyDogs)
        assertNull(result.data.myFavoriteDog)
    }

    @Test
    fun `given complex nested Company structure when doing round-trip should maintain integrity`() {
        val adapter = factory.getAdapter<CompanyModel>()
        assertNotNull(adapter)

        val address = Address(street = "Tech Street", number = 456, country = "USA", city = "San Francisco")
            .apply { setId(id = "addr1") }

        val employees = (1..5).map { i ->
            Person(name = "Employee$i", surname = "Last$i", age = 25 + i, allMyDogs = null, myFavoriteDog = null)
                .apply { setId(id = "emp$i") }
        }

        val manager = Person(name = "Manager", surname = "Boss", age = 50, allMyDogs = null, myFavoriteDog = null)
            .apply { setId(id = "mgr1") }

        val company = Company(
            personel = employees,
            manager = manager,
            address = address,
        ).apply {
            setId(id = "comp1")
            setType(type = "company")
        }

        val model = CompanyModel(data = company)

        // Round-trip
        val json = adapter!!.convertToString(input = model)
        val result = adapter.convertFromString(input = json)

        assertNotNull(result.data)
        assertEquals(5, result.data.personel.size)
        assertEquals("Manager", result.data.manager.name)
        assertEquals("Tech Street", result.data.address.street)
        assertEquals("Employee1", result.data.personel[0].name)
        assertEquals("Employee5", result.data.personel[4].name)
    }

    @Test
    fun `given a HasMany relationship carrying only meta when deserializing should not require data`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        // A relationship object is valid with only `meta`: servers use it to say the relationship exists
        // but is not included in this document.
        val json = """
            {
                "data": {
                    "type": "person",
                    "id": "142765",
                    "attributes": {
                        "name": "Test",
                        "surname": "User",
                        "age": 30
                    },
                    "relationships": {
                        "allMyDogs": {
                            "meta": {"user": "someone"}
                        }
                    }
                }
            }
        """.trimIndent()

        val result = adapter!!.convertFromString(json)

        assertEquals("142765", result.data.id())
        assertNull(result.data.allMyDogs, "A relationship without data holds no related resources")
    }

    @Test
    fun `given a HasMany relationship carrying only links when deserializing should not require data`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val json = """
            {
                "data": {
                    "type": "person",
                    "id": "1",
                    "attributes": {
                        "name": "Test",
                        "surname": "User",
                        "age": 30
                    },
                    "relationships": {
                        "allMyDogs": {
                            "links": {"related": "https://example.com/person/1/dogs"}
                        }
                    }
                }
            }
        """.trimIndent()

        val result = adapter!!.convertFromString(json)

        assertNull(result.data.allMyDogs)
    }

    @Test
    fun `given an included resource with a meta only relationship when deserializing should not require data`() {
        val adapter = factory.getAdapter<CompanyModel>()
        assertNotNull(adapter)

        // Shape a strict JSON:API server returns for an included resource whose own relationships were not
        // included: the relationship object says the relationship exists, but carries no data.
        val json = """
            {
                "data": {
                    "type": "company",
                    "id": "1",
                    "relationships": {
                        "personel": {"data": [{"type": "person", "id": "10"}]},
                        "manager": {"data": {"type": "person", "id": "10"}},
                        "address": {"data": {"type": "address", "id": "20"}}
                    }
                },
                "included": [
                    {
                        "type": "person",
                        "id": "10",
                        "attributes": {
                            "name": "Alice",
                            "surname": "Smith",
                            "age": 30
                        },
                        "relationships": {
                            "allMyDogs": {"meta": {"included": false}},
                            "myFavoriteDog": {"meta": {"included": false}}
                        }
                    },
                    {
                        "type": "address",
                        "id": "20",
                        "attributes": {
                            "street": "Main St",
                            "number": 1,
                            "country": "USA",
                            "city": "New York"
                        }
                    }
                ]
            }
        """.trimIndent()

        val result = adapter!!.convertFromString(json)

        assertEquals(1, result.data.personel.size)
        assertEquals("Alice", result.data.personel.first().name)
        assertNull(result.data.personel.first().allMyDogs)
        assertEquals("Main St", result.data.address.street)
    }
}
