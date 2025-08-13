package ca.uhn.fhir.jpa.starter;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.api.CacheControlDirective;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.api.ServerValidationModeEnum;
import ca.uhn.fhir.rest.client.interceptor.LoggingInterceptor;
import ca.uhn.fhir.rest.client.interceptor.UrlTenantSelectionInterceptor;
import ca.uhn.fhir.rest.server.provider.ProviderConstants;
import org.hl7.fhir.instance.model.api.IIdType;
import org.hl7.fhir.r4.model.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, classes = {Application.class}, properties =
	{
		"spring.datasource.url=jdbc:h2:mem:dbr4-mt",
		"hapi.fhir.fhir_version=r4",
		"hapi.fhir.subscription.websocket_enabled=true",
		"hapi.fhir.cr_enabled=false",
		"hapi.fhir.partitioning.partitioning_include_in_search_hashes=false",
		"hapi.fhir.partitioning.request_tenant_partitioning_mode=true",
	})
class MultitenantServerR4ITConditionalIssue {

	private static final org.slf4j.Logger ourLog = org.slf4j.LoggerFactory.getLogger(ExampleServerDstu2IT.class);
	private static UrlTenantSelectionInterceptor ourClientTenantInterceptor;
	private IGenericClient ourClient;
	private FhirContext ourCtx;
	@LocalServerPort
	private int port;

	// This test passes, when it uses different conditions
	@Test
	void testConditionalUpdateTwoTenantsInARowDifferentConditions() {
		// Create Patient
		Patient pt = new Patient();
		pt.addName().setFamily("Adams");
		// In Tenant A
		ourClientTenantInterceptor.setTenantId("TENANT-A");
		IIdType idA = ourClient.update().resource(pt).conditional().where(Patient.FAMILY.contains().value("Ada")).execute().getId();
		Bundle searchResultA = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
		assertEquals(1, searchResultA.getEntry().size());
		// In tenant B
		ourClientTenantInterceptor.setTenantId("TENANT-B");
		IIdType idB = ourClient.update().resource(pt).conditional().where(Patient.FAMILY.contains().value("Adam")).execute().getId();
		Bundle searchResultB = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
		assertEquals(1, searchResultB.getEntry().size());

		Assertions.assertNotEquals(idA.getIdPart(), idB.getIdPart());
	}


	// This test fails, when using the exact same
	@Test
	void testConditionalUpdateTwoTenantsInARowFailing() {
		// Create Patient
		Patient pt = new Patient();
		pt.addName().setFamily("Adams");
		// In Tenant A
		ourClientTenantInterceptor.setTenantId("TENANT-A");
		IIdType idA = ourClient.update().resource(pt).conditional().where(Patient.FAMILY.contains().value("Ada")).execute().getId();
		Bundle searchResultA = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
		assertEquals(1, searchResultA.getEntry().size());

		// In tenant B
		ourClientTenantInterceptor.setTenantId("TENANT-B");
		IIdType idB = ourClient.update().resource(pt).conditional().where(Patient.FAMILY.contains().value("Ada")).execute().getId();
		Bundle searchResultB = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
		assertEquals(1, searchResultB.getEntry().size());

		Assertions.assertNotEquals(idA.getIdPart(), idB.getIdPart());
	}

	// Another different test failing
	@Test
	void testConditionalUpdateDifferentResources() {
		Coding tagExample =  new Coding("tagSystem","tagValue","tagDisplay");

		// Create Patient
		Patient pt = new Patient();
		pt.getMeta().addTag(tagExample);

		// Create Organization
		Organization organization = new Organization();
		organization.getMeta().addTag(tagExample);

		// In Tenant A
		ourClientTenantInterceptor.setTenantId("TENANT-A");
		{
			ourClient.update().resource(pt).conditionalByUrl("Patient?_tag=|tagValue").execute().getId();

			ourClient.update().resource(organization).conditionalByUrl("Organization?_tag=|tagValue").execute().getId();

			Bundle searchResultA = ourClient.search().forResource(Organization.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
			assertEquals(1, searchResultA.getEntry().size());

		}
		ourClientTenantInterceptor.setTenantId("TENANT-B");
		{
			IIdType idA = ourClient.update().resource(pt).conditionalByUrl("Patient?_tag=|tagValue").execute().getId();
//			IIdType idOrgA = ourClient.update().resource(organization).conditionalByUrl("Organization?_tag=|tagValue").execute().getId();

			Bundle searchResultA = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
			assertEquals(1, searchResultA.getEntry().size());

		}
	}

	// Introducing delay between the 2 operations prevents the issue, hence why I think it is related to cache
	@Test
	void testConditionalUpdateTwoTenantsWithDelay() {
		// Create Patient
		Patient pt = new Patient();
		pt.addName().setFamily("Adams");
		// In Tenant A
		ourClientTenantInterceptor.setTenantId("TENANT-A");
		IIdType idA = ourClient.update().resource(pt).conditional().where(Patient.FAMILY.contains().value("Ada")).execute().getId();
		Bundle searchResultA = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
		assertEquals(1, searchResultA.getEntry().size());
		try {
			Thread.sleep(90000);
		} catch (InterruptedException e) {
			throw new RuntimeException(e);
		}
		// In tenant B
		ourClientTenantInterceptor.setTenantId("TENANT-B");
		IIdType idB = ourClient.update().resource(pt).conditional().where(Patient.FAMILY.contains().value("Ada")).execute().getId();
		Bundle searchResultB = ourClient.search().forResource(Patient.class).returnBundle(Bundle.class).cacheControl(new CacheControlDirective().setNoCache(true)).execute();
		assertEquals(1, searchResultB.getEntry().size());

		Assertions.assertNotEquals(idA.getIdPart(), idB.getIdPart());
	}


	@BeforeEach
	void beforeEach() {

		ourClientTenantInterceptor = new UrlTenantSelectionInterceptor();
		ourCtx = FhirContext.forR4();
		ourCtx.getRestfulClientFactory().setServerValidationMode(ServerValidationModeEnum.NEVER);
		ourCtx.getRestfulClientFactory().setSocketTimeout(1200 * 1000);
		String ourServerBase = "http://localhost:" + port + "/fhir/";
		ourClient = ourCtx.newRestfulGenericClient(ourServerBase);
		ourClient.registerInterceptor(new LoggingInterceptor(true));
		ourClient.registerInterceptor(ourClientTenantInterceptor);

		// Create tenant A
		ourClientTenantInterceptor.setTenantId("DEFAULT");
		ourClient
			.operation()
			.onServer()
			.named(ProviderConstants.PARTITION_MANAGEMENT_CREATE_PARTITION)
			.withParameter(Parameters.class, ProviderConstants.PARTITION_MANAGEMENT_PARTITION_ID, new IntegerType(2))
			.andParameter(ProviderConstants.PARTITION_MANAGEMENT_PARTITION_NAME, new CodeType("TENANT-A"))
			.execute();
		// Create tenant B
		ourClient
			.operation()
			.onServer()
			.named(ProviderConstants.PARTITION_MANAGEMENT_CREATE_PARTITION)
			.withParameter(Parameters.class, ProviderConstants.PARTITION_MANAGEMENT_PARTITION_ID, new IntegerType(3))
			.andParameter(ProviderConstants.PARTITION_MANAGEMENT_PARTITION_NAME, new CodeType("TENANT-B"))
			.execute();
	}
}
