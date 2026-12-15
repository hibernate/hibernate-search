package org.hibernate.search.util.impl.integrationtest.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.ImageNameSubstitutor;

public final class RyukImageNameSubstitutor extends ImageNameSubstitutor {

	private static final String FROM_PREFIX = "FROM ";

	@Override
	public DockerImageName apply(DockerImageName original) {
		String registry = original.getRegistry();
		if ( !"testcontainers/ryuk".equals( original.getRepository() )
				|| !( registry.isEmpty() || "docker.io".equals( registry ) ) ) {
			return original;
		}

		String containerDirectory = System.getProperty( "org.hibernate.search.integrationtest.container.directory" );
		if ( containerDirectory == null || containerDirectory.isBlank() ) {
			return original;
		}

		Path dockerfile = Path.of( containerDirectory ).resolve( "ryuk.Dockerfile" );
		try {
			return Files.readAllLines( dockerfile ).stream()
					.filter( line -> line.startsWith( FROM_PREFIX ) )
					.map( line -> DockerImageName.parse( line.substring( FROM_PREFIX.length() ).trim() ) )
					.findFirst()
					.orElseThrow( () -> new IllegalStateException( "No FROM line in " + dockerfile ) );
		}
		catch (IOException e) {
			throw new IllegalStateException( "Unable to read Dockerfile " + dockerfile, e );
		}
	}

	@Override
	protected String getDescription() {
		return "Hibernate Search Ryuk Dockerfile";
	}
}
