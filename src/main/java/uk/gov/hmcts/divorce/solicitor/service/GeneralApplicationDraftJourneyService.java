package uk.gov.hmcts.divorce.solicitor.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.divorce.divorcecase.model.Applicant;
import uk.gov.hmcts.divorce.divorcecase.model.CaseData;
import uk.gov.hmcts.divorce.divorcecase.model.GeneralApplication;
import uk.gov.hmcts.divorce.divorcecase.model.InterimApplicationOptions;
import uk.gov.hmcts.divorce.divorcecase.model.InterimApplicationType;
import uk.gov.hmcts.divorce.divorcecase.model.State;

@Service
@RequiredArgsConstructor
public class GeneralApplicationDraftJourneyService {

    private final GeneralApplicationDraftSubmissionService generalApplicationDraftSubmissionService;

    public void prepareAboutToStart(CaseDetails<CaseData, State> details) {
        CaseData data = details.getData();
        data.setGeneralApplication(GeneralApplication.builder().build());
    }

    public void prepareAboutToSubmit(CaseDetails<CaseData, State> details, Applicant applicant) {
        prepareAboutToSubmit(details, applicant, InterimApplicationType.DIGITISED_GENERAL_APPLICATION_D11);
    }

    public void prepareAboutToSubmit(CaseDetails<CaseData, State> details,
                                     Applicant applicant, InterimApplicationType interimApplicationType) {
        InterimApplicationOptions options = applicant.getInterimApplicationOptions();
        options.setInterimApplicationType(interimApplicationType);
        generalApplicationDraftSubmissionService.buildGeneralApplication(
            details,
            details.getData(),
            applicant
        );
    }

    public void prepareAboutToSubmitForSearchGovRecords(CaseDetails<CaseData, State> details) {
        Applicant applicant = details.getData().getApplicant1();
        InterimApplicationOptions options = applicant.getInterimApplicationOptions();
        options.setInterimApplicationType(InterimApplicationType.SEARCH_GOV_RECORDS);
        generalApplicationDraftSubmissionService.buildGeneralApplication(
            details,
            details.getData(),
            applicant
        );
    }
}
