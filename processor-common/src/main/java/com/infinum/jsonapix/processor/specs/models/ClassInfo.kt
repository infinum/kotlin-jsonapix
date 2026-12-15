package com.infinum.jsonapix.processor.specs.models

import com.infinum.jsonapix.processor.models.RelationshipProperty
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.PropertySpec

internal data class ClassInfo(
    val type: String,
    val isNullable: Boolean,
    val jsonWrapperClassName: ClassName,
    val jsonWrapperListClassName: ClassName,
    val resourceObjectClassName: ClassName,
    val attributesWrapperClassName: ClassName?,
    val relationshipsObjectClassName: ClassName?,
    val includedStatement: CodeBlock?,
    val includedListStatement: CodeBlock?,
    val metaInfo: MetaInfo?,
    val linksInfo: LinksInfo?,
    val modelProperties: List<PropertySpec>,
    val relationships: List<RelationshipProperty>,
)
