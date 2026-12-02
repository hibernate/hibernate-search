/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Red Hat Inc. and Hibernate Authors
 */
package org.hibernate.search.mapper.orm.outboxpolling.avro.impl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.Map;

import org.hibernate.search.mapper.orm.outboxpolling.avro.generated.impl.DirtinessDescriptorDto;
import org.hibernate.search.mapper.orm.outboxpolling.avro.generated.impl.DocumentRouteDescriptorDto;
import org.hibernate.search.mapper.orm.outboxpolling.avro.generated.impl.DocumentRoutesDescriptorDto;
import org.hibernate.search.mapper.orm.outboxpolling.avro.generated.impl.PojoIndexingQueueEventPayloadDto;
import org.hibernate.search.mapper.orm.outboxpolling.logging.impl.Log;
import org.hibernate.search.mapper.pojo.work.spi.PojoIndexingQueueEventPayload;
import org.hibernate.search.util.common.logging.impl.LoggerFactory;

import org.apache.avro.Schema;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.io.Encoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificData;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.avro.specific.SpecificDatumWriter;

public final class EventPayloadSerializationUtils {

	private static final Log log = LoggerFactory.make( Log.class, MethodHandles.lookup() );
	// Resolve our generated records locally, while other classes use Avro's normal resolution.
	private static final SpecificData SPECIFIC_DATA = createSpecificData();

	private EventPayloadSerializationUtils() {
	}

	private static SpecificData createSpecificData() {
		// The Avro "full name" of a generated record equals the Java class name (its namespace is the package),
		// so we can key our known classes directly by Schema#getFullName().
		Map<String, Class<?>> knownClasses = Map.of(
				PojoIndexingQueueEventPayloadDto.class.getName(), PojoIndexingQueueEventPayloadDto.class,
				DocumentRoutesDescriptorDto.class.getName(), DocumentRoutesDescriptorDto.class,
				DocumentRouteDescriptorDto.class.getName(), DocumentRouteDescriptorDto.class,
				DirtinessDescriptorDto.class.getName(), DirtinessDescriptorDto.class
		);
		return new SpecificData() {
			@Override
			public Class<?> getClass(Schema schema) {
				Class<?> known = knownClasses.get( schema.getFullName() );
				return known != null ? known : super.getClass( schema );
			}
		};
	}

	public static byte[] serialize(PojoIndexingQueueEventPayload payload) {
		SpecificDatumWriter<PojoIndexingQueueEventPayloadDto> writer =
				new SpecificDatumWriter<>( PojoIndexingQueueEventPayloadDto.class );

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		Encoder encoder = EncoderFactory.get().directBinaryEncoder( out, null );

		try {
			writer.write( EventPayloadToDtoConverterUtils.convert( payload ), encoder );
			encoder.flush();
		}
		catch (IOException | RuntimeException e) {
			throw log.unableToSerializeOutboxEventPayloadWithAvro( e.getMessage(), e );
		}

		return out.toByteArray();
	}

	public static PojoIndexingQueueEventPayload deserialize(byte[] payloadData) {
		SpecificDatumReader<PojoIndexingQueueEventPayloadDto> reader = new SpecificDatumReader<>(
				PojoIndexingQueueEventPayloadDto.getClassSchema(), PojoIndexingQueueEventPayloadDto.getClassSchema(),
				SPECIFIC_DATA );

		ByteArrayInputStream in = new ByteArrayInputStream( payloadData );
		BinaryDecoder decoder = DecoderFactory.get().binaryDecoder( in, null );

		try {
			return EventPayloadFromDtoConverterUtils.convert( reader.read( null, decoder ) );
		}
		catch (IOException | RuntimeException e) {
			throw log.unableToDeserializeOutboxEventPayloadWithAvro( e.getMessage(), e );
		}
	}
}
