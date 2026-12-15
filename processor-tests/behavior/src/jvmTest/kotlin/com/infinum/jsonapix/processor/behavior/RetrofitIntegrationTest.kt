package com.infinum.jsonapix.processor.behavior

import com.infinum.jsonapix.TypeAdapterFactory
import com.infinum.jsonapix.copyModel
import com.infinum.jsonapix.core.adapters.AdapterFactory
import com.infinum.jsonapix.core.adapters.TypeAdapter
import com.infinum.jsonapix.core.adapters.getAdapter
import com.infinum.jsonapix.core.resources.Relationship
import com.infinum.jsonapix.core.resources.ResourceIdentifier
import com.infinum.jsonapix.data.models.Breeder
import com.infinum.jsonapix.data.models.BreederModel
import com.infinum.jsonapix.data.models.Dog
import com.infinum.jsonapix.data.models.DogModel
import com.infinum.jsonapix.data.models.Kennel
import com.infinum.jsonapix.data.models.KennelModel
import com.infinum.jsonapix.data.models.Owner
import com.infinum.jsonapix.data.models.OwnerItem
import com.infinum.jsonapix.data.models.OwnerList
import com.infinum.jsonapix.data.models.OwnerModel
import com.infinum.jsonapix.data.models.Person
import com.infinum.jsonapix.data.models.PersonItem
import com.infinum.jsonapix.data.models.PersonList
import com.infinum.jsonapix.data.models.PersonModel
import com.infinum.jsonapix.data.models.PersonRootMeta
import com.infinum.jsonapix.data.models.PersonalError
import com.infinum.jsonapix.data.models.Registration
import com.infinum.jsonapix.data.models.RegistrationModel
import com.infinum.jsonapix.data.models.Shelter
import com.infinum.jsonapix.data.models.ShelterModel
import com.infinum.jsonapix.linkDog
import com.infinum.jsonapix.linkMyFavoriteDog
import com.infinum.jsonapix.linkResidentDog
import com.infinum.jsonapix.retrofit.JsonXConverterFactory
import com.infinum.jsonapix.retrofit.JsonXHttpException
import com.infinum.jsonapix.retrofit.JsonXMediaTypes
import com.infinum.jsonapix.retrofit.JsonXRequestBodyConverter
import com.infinum.jsonapix.retrofit.JsonXResponseBodyConverter
import java.nio.charset.Charset
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit

/**
 * Integration tests for Retrofit module components.
 * Tests the complete workflow of request/response body conversion with Retrofit.
 */
@Suppress("StringLiteralDuplication", "StringShouldBeRawString", "LargeClass", "TooManyFunctions")
internal class RetrofitIntegrationTest {

    private lateinit var factory: TypeAdapterFactory
    private lateinit var converterFactory: JsonXConverterFactory

    @BeforeTest
    fun setup() {
        factory = TypeAdapterFactory()
        converterFactory = JsonXConverterFactory(adapterFactory = factory)
    }

    @Test
    fun `given a JsonXConverterFactory when getting response body converter for PersonModel should return valid converter`() {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .addConverterFactory(converterFactory)
            .build()

        val converter = converterFactory.responseBodyConverter(
            type = PersonModel::class.java,
            annotations = emptyArray(),
            retrofit = retrofit,
        )

        assertNotNull(converter, "Response body converter should not be null")
        assertTrue(converter is JsonXResponseBodyConverter<*>, "Should be JsonXResponseBodyConverter")
    }

    @Test
    fun `given a JsonXConverterFactory when getting request body converter for PersonModel should return valid converter`() {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .addConverterFactory(converterFactory)
            .build()

        val converter = converterFactory.requestBodyConverter(
            type = PersonModel::class.java,
            parameterAnnotations = emptyArray(),
            methodAnnotations = emptyArray(),
            retrofit = retrofit,
        )

        assertNotNull(converter, "Request body converter should not be null")
        assertTrue(converter is JsonXRequestBodyConverter<*>, "Should be JsonXRequestBodyConverter")
    }

    @Test
    fun `given a JsonXResponseBodyConverter when converting valid JSON response body should return PersonModel`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val json = """
            {
                "data": {
                    "type": "person",
                    "id": "1",
                    "attributes": {
                        "name": "Alice",
                        "surname": "Johnson",
                        "age": 28
                    }
                }
            }
        """.trimIndent()

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Converted result should not be null")
        assertEquals("Alice", result?.data?.name)
        assertEquals("Johnson", result?.data?.surname)
        assertEquals(28, result?.data?.age)
        assertEquals("1", result?.data?.id())
    }

    @Test
    fun `given a JsonXResponseBodyConverter when converting PersonList response should return list of persons`() {
        val adapter = factory.getAdapter<PersonList>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val json = """
            {
                "data": [
                    {
                        "type": "person",
                        "id": "1",
                        "attributes": {
                            "name": "Bob",
                            "surname": "Smith",
                            "age": 30
                        }
                    },
                    {
                        "type": "person",
                        "id": "2",
                        "attributes": {
                            "name": "Carol",
                            "surname": "White",
                            "age": 25
                        }
                    }
                ]
            }
        """.trimIndent()

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Converted result should not be null")
        assertEquals(2, result?.data?.size)
        assertEquals("Bob", result?.data?.get(0)?.data?.name)
        assertEquals("Carol", result?.data?.get(1)?.data?.name)
    }

    @Test
    fun `given a JsonXRequestBodyConverter when converting PersonModel should create valid request body`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val person = Person(
            name = "Dave",
            surname = "Brown",
            age = 35,
            allMyDogs = null,
            myFavoriteDog = null,
        )
        val model = PersonModel(data = person)

        val requestBody = converter.convert(value = model)

        assertNotNull(requestBody, "Request body should not be null")
        assertEquals("application/json; charset=UTF-8".toMediaTypeOrNull(), requestBody?.contentType())
    }

    @Test
    fun `given a JsonXRequestBodyConverter built with the JSON API media type should send it with no charset`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!, mediaType = JsonXMediaTypes.JSON_API)
        val person = Person(name = "Dave", surname = "Brown", age = 35, allMyDogs = null, myFavoriteDog = null)
        val model = PersonModel(data = person)

        val requestBody = converter.convert(value = model)

        assertNotNull(requestBody, "Request body should not be null")
        assertEquals("application/vnd.api+json".toMediaTypeOrNull(), requestBody?.contentType())
    }

    @Test
    fun `given a JsonXRequestBodyConverter built with a media type that declares a charset should encode the body in it`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(
            typeAdapter = adapter!!,
            mediaType = "application/json; charset=ISO-8859-1".toMediaType(),
        )
        // One byte in ISO-8859-1 and two in UTF-8, so reading the body back as ISO-8859-1 only
        // yields this name if the body was written in the charset the media type declares.
        val name = "Jos\u00E9"
        val person = Person(name = name, surname = "Brown", age = 35, allMyDogs = null, myFavoriteDog = null)
        val model = PersonModel(data = person)

        val requestBody = converter.convert(value = model)

        assertTrue(
            requestBody.asString(charset = Charsets.ISO_8859_1).contains("\"name\":\"$name\""),
            "Body should be encoded in the charset the media type declares",
        )
    }

    // The media type parameter has a default, so Kotlin callers compile either way. These pin the
    // constructors that callers compiled against an earlier release, and Java callers, bind to.
    @Test
    fun `given the converters when the media type is not passed should still expose the single argument constructors`() {
        assertNotNull(
            JsonXConverterFactory::class.java.getConstructor(AdapterFactory::class.java),
            "JsonXConverterFactory(AdapterFactory) should still exist",
        )
        assertNotNull(
            JsonXRequestBodyConverter::class.java.getConstructor(TypeAdapter::class.java),
            "JsonXRequestBodyConverter(TypeAdapter) should still exist",
        )
    }

    @Test
    fun `given a JsonXConverterFactory built with a request media type should hand it to the request converter`() {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .addConverterFactory(converterFactory)
            .build()
        val factoryWithMediaType = JsonXConverterFactory(
            adapterFactory = factory,
            requestMediaType = JsonXMediaTypes.JSON_API,
        )

        val converter = factoryWithMediaType.requestBodyConverter(
            type = PersonModel::class.java,
            parameterAnnotations = emptyArray(),
            methodAnnotations = emptyArray(),
            retrofit = retrofit,
        )

        @Suppress("UNCHECKED_CAST")
        val typedConverter = converter as JsonXRequestBodyConverter<PersonModel>
        val person = Person(name = "Dave", surname = "Brown", age = 35, allMyDogs = null, myFavoriteDog = null)
        val requestBody = typedConverter.convert(value = PersonModel(data = person))

        assertEquals("application/vnd.api+json".toMediaTypeOrNull(), requestBody?.contentType())
    }

    @Test
    fun `given a JsonXRequestBodyConverter when converting model should create valid JSON content`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val person = Person(
            name = "Emma",
            surname = "Davis",
            age = 29,
            allMyDogs = null,
            myFavoriteDog = null,
        )
        val model = PersonModel(data = person)

        val requestBody = converter.convert(value = model)
        assertNotNull(requestBody)

        // Read the content of the request body
        val buffer = okio.Buffer()
        requestBody?.writeTo(buffer)
        val content = buffer.readUtf8()

        assertTrue(content.contains("Emma"), "Request body should contain name")
        assertTrue(content.contains("Davis"), "Request body should contain surname")
        assertTrue(content.contains("29"), "Request body should contain age")
    }

    @Test
    fun `given a JsonXResponseBodyConverter when converting response with relationships should include included resources`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val json = Fixtures.PERSON_ONE_AND_MANY_REL

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Result should not be null")
        assertNotNull(result?.data?.myFavoriteDog, "myFavoriteDog should be populated from included")
        assertNotNull(result?.data?.allMyDogs, "allMyDogs should be populated from included")
        assertEquals(2, result?.data?.allMyDogs?.size, "Should have 2 dogs")
        assertEquals("Bella", result?.data?.myFavoriteDog?.name)
    }

    @Test
    fun `given a JsonXRequestBodyConverter when converting a model with relationships should write a request document with no nulls and no included`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val dog1 = Dog(name = "Max", age = 3).apply { setId(id = "1") }
        val dog2 = Dog(name = "Rex", age = 5).apply { setId(id = "2") }
        val person = Person(
            name = "Frank",
            surname = "Miller",
            age = 40,
            allMyDogs = listOf(dog1, dog2),
            myFavoriteDog = dog1,
        ).apply { setId(id = "10") }
        val model = PersonModel(data = person)

        val content = converter.convert(value = model).asString()

        assertEquals(Fixtures.PERSON_REQUEST_BODY_WITH_RELATIONSHIPS, content)
    }

    @Test
    fun `given a JsonXRequestBodyConverter when converting a model with no relationships should write a request document with no nulls and no included`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val person = Person(
            name = "Frank",
            surname = "Miller",
            age = 40,
            allMyDogs = null,
            myFavoriteDog = null,
        ).apply { setId(id = "10") }
        val model = PersonModel(data = person)

        val content = converter.convert(value = model).asString()

        assertEquals(Fixtures.PERSON_REQUEST_BODY_NO_RELATIONSHIPS, content)
    }

    @Test
    fun `given a JsonXRequestBodyConverter when the model has a root meta should keep meta in the request document`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val person = Person(
            name = "Frank",
            surname = "Miller",
            age = 40,
            allMyDogs = null,
            myFavoriteDog = null,
        ).apply { setId(id = "10") }
        val model = PersonModel(data = person, rootMeta = PersonRootMeta(owner = "Frank"))

        val content = converter.convert(value = model).asString()

        assertEquals(Fixtures.PERSON_REQUEST_BODY_WITH_ROOT_META, content)
    }

    @Test
    fun `given a JsonXRequestBodyConverter when converting a list model should write a request document with no nulls and no included`() {
        val adapter = factory.getAdapter<PersonList>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val person = Person(
            name = "Frank",
            surname = "Miller",
            age = 40,
            allMyDogs = listOf(Dog(name = "Max", age = 3).apply { setId(id = "1") }),
            myFavoriteDog = null,
        ).apply { setId(id = "10") }
        val personList = PersonList(data = listOf(PersonItem(person)))

        val content = converter.convert(value = personList).asString()

        assertEquals(Fixtures.PERSON_LIST_REQUEST_BODY, content)
    }

    @Test
    fun `given a Retrofit instance with JsonXConverterFactory when making multiple conversions should work correctly`() {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .addConverterFactory(converterFactory)
            .build()

        // Test multiple different types
        val personConverter = converterFactory.responseBodyConverter(
            type = PersonModel::class.java,
            annotations = emptyArray(),
            retrofit = retrofit,
        )
        val dogConverter = converterFactory.responseBodyConverter(
            type = DogModel::class.java,
            annotations = emptyArray(),
            retrofit = retrofit,
        )

        assertNotNull(personConverter, "Person converter should not be null")
        assertNotNull(dogConverter, "Dog converter should not be null")
    }

    @Test
    fun `given a JsonXResponseBodyConverter when converting response with links should preserve links`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val json = """
            {
                "data": {
                    "type": "person",
                    "id": "1",
                    "attributes": {
                        "name": "Grace",
                        "surname": "Wilson",
                        "age": 27
                    },
                    "links": {
                        "self": "https://api.example.com/persons/1"
                    }
                },
                "links": {
                    "self": "https://api.example.com/persons/1"
                }
            }
        """.trimIndent()

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Result should not be null")
        assertNotNull(result?.rootLinks, "Root links should not be null")
        assertNotNull(result?.resourceObjectLinks, "Resource links should not be null")
    }

    @Test
    fun `given a JsonXResponseBodyConverter when converting response with meta should preserve meta`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val json = Fixtures.PERSON_WITH_ROOT_META

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Result should not be null")
        assertNotNull(result?.rootMeta, "Root meta should not be null")
    }

    @Test
    fun `given a JsonXConverterFactory when used in complete Retrofit setup should integrate seamlessly`() {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .addConverterFactory(converterFactory)
            .build()

        // Verify both request and response converters can be created
        val requestConverter = converterFactory.requestBodyConverter(
            type = PersonModel::class.java,
            parameterAnnotations = emptyArray(),
            methodAnnotations = emptyArray(),
            retrofit = retrofit,
        )
        val responseConverter = converterFactory.responseBodyConverter(
            type = PersonModel::class.java,
            annotations = emptyArray(),
            retrofit = retrofit,
        )

        assertNotNull(requestConverter, "Request converter should be created")
        assertNotNull(responseConverter, "Response converter should be created")

        // Test round-trip conversion
        val person = Person(name = "Henry", surname = "Taylor", age = 33, allMyDogs = null, myFavoriteDog = null)
        val model = PersonModel(data = person)

        @Suppress("UNCHECKED_CAST")
        val typedRequestConverter = requestConverter as JsonXRequestBodyConverter<PersonModel>
        val requestBody = typedRequestConverter.convert(value = model)
        assertNotNull(requestBody)

        // Extract the JSON from request body
        val buffer = okio.Buffer()
        requestBody?.writeTo(buffer)
        val json = buffer.readUtf8()

        // Convert back using response converter
        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        @Suppress("UNCHECKED_CAST")
        val typedResponseConverter = responseConverter as JsonXResponseBodyConverter<PersonModel>
        val result = typedResponseConverter.convert(value = responseBody)

        assertNotNull(result)
        assertEquals("Henry", result?.data?.name)
        assertEquals("Taylor", result?.data?.surname)
        assertEquals(33, result?.data?.age)
    }

    @Test
    fun `given a JsonXResponseBodyConverter when converting empty data response should handle gracefully`() {
        val adapter = factory.getAdapter<PersonList>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val json = """
            {
                "data": []
            }
        """.trimIndent()

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Result should not be null")
        assertEquals(0, result?.data?.size, "Data should be empty list")
    }

    @Test
    fun `given a JsonXRequestBodyConverter when converting model with null relationships should handle gracefully`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXRequestBodyConverter(typeAdapter = adapter!!)
        val person = Person(
            name = "Ian",
            surname = "Anderson",
            age = 45,
            allMyDogs = null,
            myFavoriteDog = null,
        )
        val model = PersonModel(data = person)

        val requestBody = converter.convert(value = model)
        assertNotNull(requestBody)

        val buffer = okio.Buffer()
        requestBody?.writeTo(buffer)
        val content = buffer.readUtf8()

        assertTrue(content.contains("Ian"), "Should contain person name")
        // Relationships with null values should be handled properly
    }

    @Test
    fun `given converters when handling large payloads should work efficiently`() {
        val adapter = factory.getAdapter<PersonList>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)

        // Create a large JSON payload with many persons
        val persons = (1..100).joinToString(separator = ",") { i ->
            """
            {
                "type": "person",
                "id": "$i",
                "attributes": {
                    "name": "Person$i",
                    "surname": "Last$i",
                    "age": ${20 + i}
                }
            }
            """.trimIndent()
        }
        val json = """
            {
                "data": [$persons]
            }
        """.trimIndent()

        val responseBody = json.toResponseBody("application/json".toMediaTypeOrNull())

        val result = converter.convert(value = responseBody)

        assertNotNull(result, "Result should not be null")
        assertEquals(100, result?.data?.size, "Should have 100 persons")
        assertEquals("Person1", result?.data?.get(0)?.data?.name)
        assertEquals("Person100", result?.data?.get(99)?.data?.name)
    }

    @Test
    fun `given JsonXHttpException when created with errors should store them correctly`() {
        val errors = listOf(
            PersonalError(desc = "Error 1"),
            PersonalError(desc = "Error 2"),
        )
        val exception = JsonXHttpException<PersonalError>(response = null, errors = errors)

        assertNotNull(exception.errors)
        assertEquals(2, exception.errors?.size)
        assertEquals("Error 1", exception.errors?.get(0)?.desc)
        assertEquals("Error 2", exception.errors?.get(1)?.desc)
        assertNull(exception.response)
    }

    @Test
    fun `given a converter when receiving invalid ResponseBody should handle gracefully`() {
        val adapter = factory.getAdapter<PersonModel>()
        assertNotNull(adapter)

        val converter = JsonXResponseBodyConverter(typeAdapter = adapter!!)
        val responseBody = "invalid json {{{{".toResponseBody("application/json".toMediaTypeOrNull())

        assertFailsWith<Exception> {
            converter.convert(value = responseBody)
        }
    }

    @Test
    fun `given a Relationship Unset when converting should leave the relationship member out`() {
        val converter = ownerRequestConverter()
        val owner = Owner(name = "Ana").apply { setId(id = "5") }

        val content = converter.convert(value = OwnerModel(data = owner)).asString()

        assertEquals(Fixtures.OWNER_REQUEST_BODY_UNSET, content)
    }

    @Test
    fun `given a Relationship Clear when converting should write a null data member`() {
        val converter = ownerRequestConverter()
        val owner = Owner(name = "Ana", myFavoriteDog = Relationship.Unlink).apply { setId(id = "5") }

        val content = converter.convert(value = OwnerModel(data = owner)).asString()

        assertEquals(Fixtures.OWNER_REQUEST_BODY_CLEAR, content)
    }

    @Test
    fun `given a Relationship To when converting should write linkage and no included`() {
        val converter = ownerRequestConverter()
        val dog = Dog(name = "Max", age = 3).apply { setId(id = "1") }
        val owner = Owner(name = "Ana", myFavoriteDog = Relationship.Included(dog)).apply { setId(id = "5") }

        val content = converter.convert(value = OwnerModel(data = owner)).asString()

        assertEquals(Fixtures.OWNER_REQUEST_BODY_TO_RESOURCE, content)
    }

    @Test
    fun `given a Relationship Linked when converting should write linkage for a resource it never fetched`() {
        val converter = ownerRequestConverter()
        val owner = Owner(name = "Ana").apply { setId(id = "5") }.linkMyFavoriteDog(id = "7")

        val content = converter.convert(value = OwnerModel(data = owner)).asString()

        assertEquals(Fixtures.OWNER_REQUEST_BODY_LINKED_RESOURCE, content)
    }

    @Test
    fun `given a response with linkage and a matching included resource should read a Relationship To`() {
        val json = """
            {
                "data": {
                    "type": "owner",
                    "id": "5",
                    "attributes": { "name": "Ana" },
                    "relationships": { "myFavoriteDog": { "data": { "type": "dog", "id": "1" } } }
                },
                "included": [
                    { "type": "dog", "id": "1", "attributes": { "name": "Max", "age": 3 } }
                ]
            }
        """.trimIndent()

        val result = ownerResponseConverter().convert(value = json.toResponseBody())

        val relationship = result?.data?.myFavoriteDog
        assertTrue(relationship is Relationship.Included, "Expected Included but was $relationship")
        assertEquals("Max", (relationship as Relationship.Included).value.name)
    }

    @Test
    fun `given a response with linkage but no matching included resource should read a Relationship Linked`() {
        val json = """
            {
                "data": {
                    "type": "owner",
                    "id": "5",
                    "attributes": { "name": "Ana" },
                    "relationships": { "myFavoriteDog": { "data": { "type": "dog", "id": "1" } } }
                },
                "included": []
            }
        """.trimIndent()

        val result = ownerResponseConverter().convert(value = json.toResponseBody())

        val relationship = result?.data?.myFavoriteDog
        assertTrue(relationship is Relationship.Linked, "Expected Linked but was $relationship")
        assertEquals("1", (relationship as Relationship.Linked).identifier.id)
        assertEquals("dog", relationship.identifier.type)
    }

    @Test
    fun `given a response with no relationship member should read a Relationship Unset`() {
        val json = """
            {
                "data": { "type": "owner", "id": "5", "attributes": { "name": "Ana" } }
            }
        """.trimIndent()

        val result = ownerResponseConverter().convert(value = json.toResponseBody())

        assertEquals(Relationship.Unset, result?.data?.myFavoriteDog)
    }

    @Test
    fun `given a response whose relationship carries a null data should read a Relationship Unset`() {
        val json = """
            {
                "data": {
                    "type": "owner",
                    "id": "5",
                    "attributes": { "name": "Ana" },
                    "relationships": { "myFavoriteDog": { "data": null } }
                }
            }
        """.trimIndent()

        val result = ownerResponseConverter().convert(value = json.toResponseBody())

        // A response never asks a client to clear anything, and a relationship object that carries
        // only links or meta says nothing about the linkage. Reading either as Clear would turn an
        // ordinary response into a request that deletes the relationship on the next write.
        assertEquals(Relationship.Unset, result?.data?.myFavoriteDog)
    }

    @Test
    fun `given a Relationship Linked when round tripping through a request should keep pointing at the same resource`() {
        val json = """
            {
                "data": {
                    "type": "owner",
                    "id": "5",
                    "attributes": { "name": "Ana" },
                    "relationships": { "myFavoriteDog": { "data": { "type": "dog", "id": "7" } } }
                },
                "included": []
            }
        """.trimIndent()

        val read = ownerResponseConverter().convert(value = json.toResponseBody())
        val content = ownerRequestConverter().convert(value = OwnerModel(data = read!!.data)).asString()

        assertEquals(Fixtures.OWNER_REQUEST_BODY_LINKED_RESOURCE, content)
    }

    @Test
    fun `given a list whose items are in different relationship states should write each one`() {
        val listAdapter = requireNotNull(factory.getAdapter<OwnerList>())
        val converter = JsonXRequestBodyConverter(typeAdapter = listAdapter)
        val dog = Dog(name = "Max", age = 3).apply { setId(id = "1") }
        val list = OwnerList(
            data = listOf(
                OwnerItem(data = Owner(name = "Ana", myFavoriteDog = Relationship.Included(dog)).apply { setId(id = "5") }),
                OwnerItem(data = Owner(name = "Bo", myFavoriteDog = Relationship.Unlink).apply { setId(id = "6") }),
            ),
        )

        val content = converter.convert(value = list).asString()

        assertEquals(Fixtures.OWNER_LIST_REQUEST_BODY_MIXED_STATES, content)
    }

    @Test
    fun `given a nullable Relationship property holding null should leave the member out`() {
        val converter = JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<ShelterModel>()))
        val shelter = Shelter(name = "Haven").apply { setId(id = "9") }

        val content = converter.convert(value = ShelterModel(data = shelter)).asString()

        // A Relationship<T>? property spells "leave this alone" twice, as null and as Unset.
        // Both read that way rather than failing to compile.
        assertEquals(Fixtures.SHELTER_REQUEST_BODY_NULL_PROPERTY, content)
    }

    @Test
    fun `given a nullable Relationship property holding Clear should write a null data member`() {
        val converter = JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<ShelterModel>()))
        val shelter = Shelter(name = "Haven", featuredDog = Relationship.Unlink).apply { setId(id = "9") }

        val content = converter.convert(value = ShelterModel(data = shelter)).asString()

        assertEquals(Fixtures.SHELTER_REQUEST_BODY_CLEAR, content)
    }

    @Test
    fun `given a model that is not a data class when linking should rebuild it through its constructor`() {
        val converter = JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<KennelModel>()))
        val kennel = Kennel(name = "Paws").apply { setId(id = "3") }.linkResidentDog(id = "2")

        val content = converter.convert(value = KennelModel(data = kennel)).asString()

        // The asserted id also pins that the helper carries type and id over, which neither a
        // constructor call nor copy does on its own.
        assertEquals(Fixtures.KENNEL_REQUEST_BODY_LINKED_RESOURCE, content)
    }

    @Test
    fun `given a model with both relationship shapes should omit the legacy null and keep the unlinked one`() {
        val converter = JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<BreederModel>()))
        val breeder = Breeder(
            name = "Ana",
            legacyDog = null,
            wrappedDog = Relationship.Unlink,
            allDogs = null,
        ).apply { setId(id = "7") }

        val content = converter.convert(value = BreederModel(data = breeder)).asString()

        // The two shapes have to disagree here: a null legacy property cannot say anything, while
        // Unlink has to survive the filter that drops the legacy one.
        assertEquals(
            Fixtures.BREEDER_REQUEST_BODY_LEGACY_NULL_WRAPPER_UNLINKED,
            content,
        )
    }

    @Test
    fun `given a model with id and type attributes when linking should keep them out of the resource identity`() {
        val converter = JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<RegistrationModel>()))
        val registration = Registration(id = "attr-id", type = "attr-type")
            .apply { setId(id = "res-id") }
            .linkDog(id = "5")

        val content = converter.convert(value = RegistrationModel(data = registration)).asString()

        // The helper takes a parameter called id, and the model declares a property of that name.
        // Reading the carried over properties through `this` is what keeps the two apart.
        assertEquals(Fixtures.REGISTRATION_REQUEST_BODY_LINKED, content)
    }

    @Test
    fun `given included carrying a different type with the same id should read a Relationship Linked`() {
        val json = """
            {
                "data": {
                    "type": "owner",
                    "id": "5",
                    "attributes": { "name": "Ana" },
                    "relationships": { "myFavoriteDog": { "data": { "type": "dog", "id": "1" } } }
                },
                "included": [
                    { "type": "person", "id": "1", "attributes": { "age": 1, "surname": "Decoy" } }
                ]
            }
        """.trimIndent()

        val result = ownerResponseConverter().convert(value = json.toResponseBody())

        val relationship = result?.data?.myFavoriteDog
        assertTrue(relationship is Relationship.Linked, "Expected Linked but was $relationship")
    }

    @Test
    fun `given a Relationship Included when writing a full document should put the resource in included`() {
        val adapter = requireNotNull(factory.getAdapter<OwnerModel>())
        val dog = Dog(name = "Max", age = 3).apply { setId(id = "1") }
        val owner = Owner(name = "Ana", myFavoriteDog = Relationship.Included(dog)).apply { setId(id = "5") }

        val document = adapter.convertToString(OwnerModel(data = owner))

        assertEquals(Fixtures.OWNER_DOCUMENT_INCLUDED_RESOURCE, document)
    }

    @Test
    fun `given a Relationship Linked when writing a full document should leave included empty`() {
        val adapter = requireNotNull(factory.getAdapter<OwnerModel>())
        val owner = Owner(
            name = "Ana",
            myFavoriteDog = Relationship.Linked(ResourceIdentifier(type = "dog", id = "9")),
        ).apply { setId(id = "5") }

        val document = adapter.convertToString(OwnerModel(data = owner))

        // This is what separates Linked from Included: linkage goes out, the resource does not.
        assertEquals(Fixtures.OWNER_DOCUMENT_LINKED_WITHOUT_INCLUDED, document)
    }

    @Test
    fun `given copyModel when unlinking should keep the resource id that copy would drop`() {
        val converter = ownerRequestConverter()
        val owner = Owner(name = "Ana").apply { setId(id = "5") }

        val content = converter.convert(
            value = OwnerModel(data = owner.copyModel(myFavoriteDog = Relationship.Unlink)),
        ).asString()

        // copy() would send "id":"0" here, because type and id are private fields on JsonApiModel
        // rather than constructor parameters, and toResourceObject falls back to id() ?: "0".
        assertEquals(Fixtures.OWNER_REQUEST_BODY_CLEAR, content)
    }

    @Test
    fun `given copyModel when setting a relationship should keep the resource id`() {
        val converter = ownerRequestConverter()
        val dog = Dog(name = "Max", age = 3).apply { setId(id = "1") }
        val owner = Owner(name = "Ana").apply { setId(id = "5") }

        val content = converter.convert(
            value = OwnerModel(data = owner.copyModel(myFavoriteDog = Relationship.Included(dog))),
        ).asString()

        assertEquals(Fixtures.OWNER_REQUEST_BODY_TO_RESOURCE, content)
    }

    @Test
    fun `given copyModel when changing only an attribute should keep the resource id`() {
        val converter = ownerRequestConverter()
        val owner = Owner(name = "Ana").apply { setId(id = "5") }

        val content = converter.convert(value = OwnerModel(data = owner.copyModel(name = "Bo"))).asString()

        // The identity is lost by copy() for any change, not only a relationship one.
        assertEquals(Fixtures.OWNER_REQUEST_BODY_ATTRIBUTE_CHANGED, content)
    }

    @Test
    fun `given a model that is not a data class when using copyModel should keep the resource id`() {
        val converter = JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<KennelModel>()))
        val kennel = Kennel(name = "Paws").apply { setId(id = "3") }

        val content = converter.convert(
            value = KennelModel(data = kennel.copyModel(residentDog = Relationship.Unlink)),
        ).asString()

        // Kennel has no copy() at all, so copyModel is the only way to reach Unlink on it.
        assertEquals(Fixtures.KENNEL_REQUEST_BODY_UNLINKED, content)
    }

    private fun ownerRequestConverter(): JsonXRequestBodyConverter<OwnerModel> =
        JsonXRequestBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<OwnerModel>()))

    private fun ownerResponseConverter(): JsonXResponseBodyConverter<OwnerModel> =
        JsonXResponseBodyConverter(typeAdapter = requireNotNull(factory.getAdapter<OwnerModel>()))

    private fun String.toResponseBody(): ResponseBody =
        toResponseBody(contentType = "application/json".toMediaTypeOrNull())

    private fun RequestBody?.asString(charset: Charset = Charsets.UTF_8): String {
        val buffer = okio.Buffer()
        requireNotNull(this) { "Request body should not be null" }.writeTo(buffer)
        return buffer.readString(charset)
    }
}
