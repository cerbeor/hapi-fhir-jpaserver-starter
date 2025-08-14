package ca.uhn.fhir.jpa.starter;

import ca.uhn.fhir.i18n.Msg;
import ca.uhn.fhir.interceptor.api.Hook;
import ca.uhn.fhir.interceptor.api.Pointcut;
import ca.uhn.fhir.interceptor.model.RequestPartitionId;
import ca.uhn.fhir.jpa.entity.PartitionEntity;
import ca.uhn.fhir.jpa.partition.IPartitionLookupSvc;
import ca.uhn.fhir.rest.api.server.RequestDetails;
import ca.uhn.fhir.rest.api.server.SystemRequestDetails;
import ca.uhn.fhir.rest.server.exceptions.BaseServerResponseException;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import ca.uhn.fhir.rest.server.exceptions.ResourceNotFoundException;
import ca.uhn.fhir.rest.server.interceptor.partition.RequestTenantPartitionInterceptor;
import jakarta.annotation.Nonnull;
import jakarta.interceptor.Interceptor;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;


/**
 * Intercepts requests, checks if partition aimed at exists, otherwise creates new partition
 * registered in BaseJpaRestfulServer
 */
@Component
@Interceptor
public class PartitionCreationInterceptor extends RequestTenantPartitionInterceptor {
	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private IPartitionLookupSvc partitionLookupSvc;

	@Hook(value = Pointcut.SERVER_INCOMING_REQUEST_POST_PROCESSED, order = -1000)
	public boolean partitionIdentifyPostProcessed(RequestDetails theRequestDetails) {
		extractPartitionIdFromRequest(theRequestDetails);
		return true;
	}

	@Hook(value = Pointcut.STORAGE_PARTITION_IDENTIFY_READ, order = -1000)
	public RequestPartitionId partitionIdentifyRead(RequestDetails theRequestDetails) {
		return extractPartitionIdFromRequest(theRequestDetails);
	}

	@Hook(value = Pointcut.STORAGE_PARTITION_IDENTIFY_CREATE, order = -1000)
	public RequestPartitionId partitionIdentifyCreate(RequestDetails theRequestDetails) {
		return extractPartitionIdFromRequest(theRequestDetails);
	}

	@Hook(value = Pointcut.STORAGE_PARTITION_IDENTIFY_ANY, order = -1000)
	public RequestPartitionId partitionIdentifyAny(RequestDetails theRequestDetails) {
		return this.extractPartitionIdFromRequest(theRequestDetails);
	}

	@Override
	@Nonnull
	protected RequestPartitionId extractPartitionIdFromRequest(RequestDetails theRequestDetails) {
		String partitionName = extractPartitionName(theRequestDetails);
		return  getOrCreatePartitionId(partitionName);
	}

	public RequestPartitionId getOrCreatePartitionId(String partitionName) {
		if (StringUtils.isBlank(partitionName)) { // ALL partitions and DEFAULT partition are set to be the same
			partitionName = "DEFAULT";
//			return RequestPartitionId.defaultPartition();
		}
		if (partitionName.equals("default") || partitionName.equals("DEFAULT") ) {
			return RequestPartitionId.defaultPartition();
		}
		try {
			PartitionEntity partitionEntity = partitionLookupSvc.getPartitionByName(partitionName);
			return partitionEntity.toRequestPartitionId();
		} catch (ResourceNotFoundException e) {
			return createPartition(partitionName);
		}
	}

//	public static boolean partitionExists(String partitionName) {
//		if (partitionName.equals("default") || partitionName.equals(DEFAULT_USER)) {
//			return true;
//		}
//		return RequestPartitionId.fromPartitionName(partitionName).getFirstPartitionIdOrNull() == null;
//	}

	public static String extractPartitionName(RequestDetails requestDetails) {
		String tenantId = requestDetails.getTenantId();
		if (StringUtils.isBlank(tenantId)) {
			return "";
//			throw new InvalidRequestException(Msg.code(343) + "No tenant ID has been specified");
		} else {
			if (requestDetails.getTenantId().equals("ConnectathonUnsafe")) {
				return "CON";
			}
			return tenantId;
		}
	}

	private RequestPartitionId createPartition(String tenantName) {
		int idAttempt = partitionLookupSvc.generateRandomUnusedPartitionId();
		PartitionEntity partitionEntity = partitionLookupSvc.createPartition(new PartitionEntity().setName(tenantName).setId(idAttempt), new SystemRequestDetails());

		//Create subscription topics
//		if (fhirContext.getVersion().getVersion().equals(FhirVersionEnum.R5)) {
//			if (mySubscriptionTopicDao == null) {
//				mySubscriptionTopicDao = myDaoRegistry.getResourceDao("SubscriptionTopic");
//			}
//			RequestDetails requestDetails =  SystemRequestDetails.forRequestPartitionId(partitionEntity.toRequestPartitionId());
//			SubscriptionTopic topic = SubscriptionTopicController.getDataQualityIssuesSubscriptionTopic();
//			try {
//				mySubscriptionTopicDao.read(topic.getIdElement(), requestDetails);
//			} catch (ResourceNotFoundException | ResourceGoneException e) {
//				mySubscriptionTopicDao.update(topic, requestDetails);
//			}
		//		SubscriptionTopic groupTopic = SubscriptionTopicController.getGroupSubscriptionTopic();
		//		try {
		//			mySubscriptionTopicDao.read(groupTopic.getIdElement(), requestDetails);
		//		} catch (ResourceNotFoundException | ResourceGoneException e) {
		//			mySubscriptionTopicDao.update(groupTopic, requestDetails);
		//		}
//		}

		return partitionEntity.toRequestPartitionId();
	}

}
