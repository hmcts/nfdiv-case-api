package uk.gov.hmcts.divorce.caseworker.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.divorce.common.ccd.PageBuilder;
import uk.gov.hmcts.divorce.divorcecase.model.ApplicationType;
import uk.gov.hmcts.divorce.divorcecase.model.CaseData;
import uk.gov.hmcts.divorce.divorcecase.model.State;
import uk.gov.hmcts.divorce.divorcecase.model.UserRole;
import uk.gov.hmcts.divorce.document.DocumentGenerator;

import static uk.gov.hmcts.divorce.divorcecase.model.State.FinalOrderComplete;
import static uk.gov.hmcts.divorce.divorcecase.model.UserRole.CASE_WORKER;
import static uk.gov.hmcts.divorce.divorcecase.model.UserRole.LEGAL_ADVISOR;
import static uk.gov.hmcts.divorce.divorcecase.model.UserRole.SOLICITOR;
import static uk.gov.hmcts.divorce.divorcecase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.divorce.divorcecase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.divorce.document.DocumentConstants.FINAL_ORDER_TEMPLATE_ID;
import static uk.gov.hmcts.divorce.document.DocumentConstants.REGENERATED_FINAL_ORDER_DOCUMENT_NAME;
import static uk.gov.hmcts.divorce.document.model.DocumentType.FINAL_ORDER_GRANTED;

@Component
@RequiredArgsConstructor
@Slf4j
public class CaseworkerRegenerateFinalOrder implements CCDConfig<CaseData, State, UserRole> {
    public static final String CASEWORKER_REGENERATE_FINAL_ORDER = "caseworker-regenerate-final-order";
    public static final String REGENERATE_FINAL_ORDER = "Regenerate FO (Revert switch)";

    private final DocumentGenerator documentGenerator;

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        new PageBuilder(configBuilder
            .event(CASEWORKER_REGENERATE_FINAL_ORDER)
            .forStates(FinalOrderComplete)
            .name(REGENERATE_FINAL_ORDER)
            .description(REGENERATE_FINAL_ORDER)
            .aboutToSubmitCallback(this::aboutToSubmit)
            .showCondition("applicant1CanIntendToSwitchToSoleFo = \"Yes\" OR applicant2CanIntendToSwitchToSoleFo = \"Yes\"")
            .showEventNotes()
            .grant(CREATE_READ_UPDATE, SUPER_USER)
            .grantHistoryOnly(CASE_WORKER, LEGAL_ADVISOR, SOLICITOR));
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(
        final CaseDetails<CaseData, State> details,
        final CaseDetails<CaseData, State> beforeDetails
    ) {
        log.info("Caseworker regenerate final order callback invoked for Case Id: {}", details.getId());

        var existingCaseData = details.getData();
        var regeneratedCaseData = CaseData.builder()
            .conditionalOrder(existingCaseData.getConditionalOrder())
            .finalOrder(existingCaseData.getFinalOrder())
            .applicationType(existingCaseData.getApplicationType())
            .divorceOrDissolution(existingCaseData.getDivorceOrDissolution())
            .application(existingCaseData.getApplication())
            .applicationType(ApplicationType.JOINT_APPLICATION)
            .build();

        if (existingCaseData.getFinalOrder().getApplicant1CanIntendToSwitchToSoleFo().equals(YesOrNo.YES))
        {
            regeneratedCaseData.setApplicant1(existingCaseData.getApplicant1());
            regeneratedCaseData.setApplicant2(existingCaseData.getApplicant2());
        } else {
            regeneratedCaseData.setApplicant1(existingCaseData.getApplicant2());
            regeneratedCaseData.setApplicant2(existingCaseData.getApplicant1());
        }

        log.info("Regenerating Final Order Granted document for Case Id: {}", details.getId());

        documentGenerator.generateAndStoreCaseDocument(
            FINAL_ORDER_GRANTED,
            FINAL_ORDER_TEMPLATE_ID,
            REGENERATED_FINAL_ORDER_DOCUMENT_NAME,
            regeneratedCaseData,
            details.getId());

        existingCaseData.getDocuments().getDocumentsGenerated()
            .addFirst(regeneratedCaseData.getDocuments().getDocumentsGenerated().getFirst());

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(existingCaseData)
            .build();
    }
}
