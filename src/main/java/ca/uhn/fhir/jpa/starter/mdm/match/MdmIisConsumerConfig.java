package ca.uhn.fhir.jpa.starter.mdm.match;

import ca.uhn.fhir.jpa.mdm.config.MdmConsumerConfig;
import ca.uhn.fhir.jpa.starter.annotations.OnR4Condition;
import ca.uhn.fhir.jpa.starter.annotations.OnR5Condition;
import ca.uhn.fhir.jpa.starter.mdm.MdmConfigCondition;
import ca.uhn.fhir.mdm.api.IMdmMatchFinderSvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

@Configuration
@Conditional(MdmConfigCondition.class)
public class MdmIisConsumerConfig extends MdmConsumerConfig {

	@Bean
	@Conditional(OnR5Condition.class)
	IMdmMatchFinderSvc mdmMatchFinderSvc() {
		return new MdmIisMatchFinderSvcR5();
	}

	@Bean
	@Conditional(OnR4Condition.class)
	IMdmMatchFinderSvc mdmMatchFinderSvcR4() {
		return new MdmIisMatchFinderSvcR4();
	}

}
