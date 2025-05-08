package ca.uhn.fhir.jpa.starter;


import ca.uhn.fhir.model.api.annotation.Description;
import ca.uhn.fhir.rest.annotation.Operation;
import ca.uhn.fhir.rest.annotation.OperationParam;
import org.hl7.fhir.Date;
import org.hl7.fhir.instance.model.api.IPrimitiveType;
import org.hl7.fhir.r4.model.Immunization;
import org.hl7.fhir.r4.model.ImmunizationRecommendation;
import org.hl7.fhir.r4.model.Parameters;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.*;
import org.immregistries.codebase.client.CodeMap;
import org.immregistries.codebase.client.CodeMapBuilder;
import org.immregistries.codebase.client.generated.Code;
import org.immregistries.codebase.client.reference.CodesetType;

import java.io.InputStream;
import java.util.Calendar;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class ImmunizationRecommendationForecastProvider {
	private static final String[] DATE_CRITERION_CODES = {"30981-5", "30980-7", "59777-3", "59778-1"};
	private static final String[] DATE_CRITERION_DISPLAYS = {"Earliest date to give", "Date vaccine due", "Latest date to give immunization", "Date when overdue for immunization"};
	private static final String IMMUNIZATION_RECOMMENDATION_DATE_CRITERION_SYSTEM = "http://hl7.org/fhir/ValueSet/immunization-recommendation-date-criterion";
	private static final String IMMUNIZATION_RECOMMENDATION_STATUS_SYSTEM = "http://hl7.org/fhir/ValueSet/immunization-recommendation-status";
	private static final String CVX = "http://hl7.org/fhir/sid/cvx";


	public static final String $_IMMDS_FORECAST = "$immds-forecast";
	public static final String ASSESSMENT_DATE = "assessmentDate";
	public static final String PATIENT = "patient";
	public static final String RECOMMENDATION = "recommendation";

	CodeMapBuilder builder = CodeMapBuilder.INSTANCE;
	CodeMap codeMap;

	public ImmunizationRecommendationForecastProvider() {
		InputStream is = this.getClass().getResourceAsStream("/Compiled.xml");
		if (is == null) {
//			logger.error("Unable to find Compiled.xml!");
		}
		codeMap = builder.getCodeMap(is);
	}

	public CodeMap getCodeMap() {
		return this.codeMap;
	}


	@Operation(name = $_IMMDS_FORECAST)
	public Parameters immdsForecastSample(
		@Description(shortDefinition = "The date on which to assess the forecast.")
		@OperationParam(name = ASSESSMENT_DATE, min = 1, max = 1, typeName = "instant")
		IPrimitiveType<Date> assessmentDate,
		@Description(shortDefinition = "Patient information.")
		@OperationParam(name = PATIENT, min = 1, max = 1)
		Patient patient,
		@Description(shortDefinition = "Patient immunization history.")
		@OperationParam(name = "immunization")
		List<Immunization> immunization
	) {
		Parameters out = new Parameters();
		ImmunizationRecommendation immunizationRecommendation = generate();
		out.addParameter().setName(RECOMMENDATION).setResource(immunizationRecommendation);
		return out;
	}


	private ImmunizationRecommendation generate() {
		ImmunizationRecommendation recommendation = new ImmunizationRecommendation();
		recommendation.addIdentifier(new Identifier().setValue(UUID.randomUUID().toString().split("-")[0]));
		recommendation.setDate(new java.util.Date());
		recommendation = addGeneratedRecommendation(recommendation);
		recommendation = addGeneratedRecommendation(recommendation);
		recommendation = addGeneratedRecommendation(recommendation);
		recommendation.setAuthority(new Reference()
			.setIdentifier(new Identifier().setSystem("AIRA_TEST").setValue("tester"))); //TODO change set system, register as org
		return recommendation;
	}

	public ImmunizationRecommendation generate(Patient patient) {
		ImmunizationRecommendation recommendation = generate();
//		recommendation.setPatient(new Reference()
//				.setReference("Patient/" + new IdType(patient.getId()).getIdPart())
////			.setIdentifier(patient.getIdentifier().stream()
////				.filter(identifier -> identifier.getSystem().equals(MRN_SYSTEM))
////				.findFirst()
////				.orElse(patient.getIdentifierFirstRep()))
//		);
		return recommendation;
	}

	public ImmunizationRecommendation addGeneratedRecommendation(ImmunizationRecommendation recommendation) {
		recommendation.setDate(new java.util.Date());
		ImmunizationRecommendation.ImmunizationRecommendationRecommendationComponent recommendationComponent = recommendation.addRecommendation()
			.setDescription("Random sample generated")
			.setForecastStatus(new CodeableConcept().addCoding(new Coding(IMMUNIZATION_RECOMMENDATION_STATUS_SYSTEM, "due", "Due")));

		Collection<Code> col =  codeMap.getCodesForTable(CodesetType.VACCINATION_CVX_CODE);
		Code cvx = col.stream().skip((int) (col.size() * Math.random())).findFirst().get();
		recommendationComponent.addVaccineCode().addCoding().setSystem(CVX).setCode(cvx.getValue()).setDisplay(cvx.getLabel());

		int randN = (int) (Math.random() * 4);
		int randDateN = (int) (1 + Math.random() * 15);
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(new java.util.Date());
		calendar.add(Calendar.DATE, randDateN);
		calendar.getTime();
		recommendationComponent.addDateCriterion()
			.setValue(calendar.getTime())
			.setCode(new CodeableConcept().addCoding(new Coding(IMMUNIZATION_RECOMMENDATION_DATE_CRITERION_SYSTEM, DATE_CRITERION_CODES[randN], DATE_CRITERION_DISPLAYS[randN])));

		return recommendation;
	}
}
