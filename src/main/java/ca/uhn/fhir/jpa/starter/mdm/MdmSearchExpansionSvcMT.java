package ca.uhn.fhir.jpa.starter.mdm;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.interceptor.model.RequestPartitionId;
import ca.uhn.fhir.jpa.partition.IRequestPartitionHelperSvc;
import ca.uhn.fhir.jpa.searchparam.SearchParameterMap;
import ca.uhn.fhir.mdm.api.IMdmLinkExpandSvc;
import ca.uhn.fhir.mdm.svc.MdmSearchExpansionResults;
import ca.uhn.fhir.mdm.svc.MdmSearchExpansionSvc;
import ca.uhn.fhir.rest.api.server.RequestDetails;
import ca.uhn.fhir.rest.api.server.SystemRequestDetails;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;



public class MdmSearchExpansionSvcMT extends MdmSearchExpansionSvc {
	private static final String EXPANSION_RESULTS = MdmSearchExpansionSvc.class.getName() + "_EXPANSION_RESULTS";
	private static final String RESOURCE_NAME = MdmSearchExpansionSvc.class.getName() + "_RESOURCE_NAME";
	private static final String QUERY_STRING = MdmSearchExpansionSvc.class.getName() + "_QUERY_STRING";
	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private FhirContext myFhirContext;

	@Autowired
	private IRequestPartitionHelperSvc myRequestPartitionHelperSvc;

	@Autowired
	private IMdmLinkExpandSvc myMdmLinkExpandSvc;

	/**
	 * This method looks through all the reference parameters within a {@link SearchParameterMap}
	 * and performs MDM expansion. This means looking for any subject/patient parameters, and
	 * expanding them to include any linked and golden resource patients. So, for example, a
	 * search for <code>Encounter?subject=Patient/1</code> might be modified to be a search
	 * for <code>Encounter?subject=Patient/1,Patient/999</code> if 999 is linked to 1 by MDM.
	 * <p>
	 * This is an internal MDM service and its API is subject to change. Use with caution!
	 * </p>
	 *
	 * @param theRequestDetails     The incoming request details
	 * @param theSearchParameterMap The parameter map to modify
	 * @param theParamTester        Determines which parameters should be expanded
	 * @return Returns the results of the expansion, which are also stored in the {@link RequestDetails} userdata map, so this service will only be invoked a maximum of once per request.
	 * @since 8.0.0
	 */
	public MdmSearchExpansionResults expandSearchAndStoreInRequestDetails(
		String theResourceName,
		@Nullable RequestDetails theRequestDetails,
		@Nonnull SearchParameterMap theSearchParameterMap,
		IParamTester theParamTester) {

		if (theRequestDetails == null) {
			return null;
		}
		/*
		 * Attempt at fixing exception raised from RequestPartionId
		 */
		if (theRequestDetails instanceof SystemRequestDetails systemRequestDetails) {
			if (systemRequestDetails.getRequestPartitionId() == null) {
				systemRequestDetails.setRequestPartitionId(RequestPartitionId.defaultPartition());
			}
		}

		return super.expandSearchAndStoreInRequestDetails(theResourceName, theRequestDetails, theSearchParameterMap, theParamTester);
	}
}
