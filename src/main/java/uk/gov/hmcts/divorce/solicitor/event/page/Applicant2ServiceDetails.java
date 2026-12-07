package uk.gov.hmcts.divorce.solicitor.event.page;

import org.apache.commons.validator.routines.EmailValidator;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Organisation;
import uk.gov.hmcts.ccd.sdk.type.OrganisationPolicy;
import uk.gov.hmcts.divorce.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.divorce.common.ccd.PageBuilder;
import uk.gov.hmcts.divorce.divorcecase.model.Applicant;
import uk.gov.hmcts.divorce.divorcecase.model.CaseData;
import uk.gov.hmcts.divorce.divorcecase.model.Solicitor;
import uk.gov.hmcts.divorce.divorcecase.model.State;

import java.util.ArrayList;
import java.util.List;

import static org.apache.commons.lang3.StringUtils.isNotEmpty;
import static uk.gov.hmcts.divorce.divorcecase.model.UserRole.APPLICANT_2_SOLICITOR;

public class Applicant2ServiceDetails implements CcdPageConfiguration {

    private static final String INVALID_APPLICANT_EMAIL_ERROR = "You have entered an invalid applicant email address. "
        + "Please check the email and enter it again, before submitting the application.";

    private static final String INVALID_SOLICITOR_EMAIL_ERROR = "You have entered an invalid solicitor email address. "
        + "Please check the email and enter it again, before submitting the application.";
    private static final String IS_APPLICANT2_REPRESENTED = "applicant2SolicitorRepresented=\"Yes\"";
    private static final String IS_RESPONDENT_NOT_REPRESENTED =
        "applicant2SolicitorRepresented=\"No\" AND applicationType=\"soleApplication\"";
    private static final String IS_APPLICANT2_REPRESENTED_OR_NOT_REPRESENTED =
        "applicant2SolicitorRepresented=\"Yes\" OR applicant2SolicitorRepresented=\"No\"";

    @Override
    public void addTo(final PageBuilder pageBuilder) {

        pageBuilder
            .page("Applicant2ServiceDetails", this::midEvent)
            .pageLabel("Service details")
            .complex(CaseData::getApplicant2)
                .mandatoryWithLabel(Applicant::getSolicitorRepresented, "Is ${labelContentTheApplicant2} represented by a solicitor?")
                .complex(Applicant::getSolicitor)

                    .mandatory(Solicitor::getName,
                        IS_APPLICANT2_REPRESENTED,
                        null,
                        "${labelContentApplicant2UC} solicitor's full name",
                        "Enter the full name of the individual solicitor who will be dealing with the case")

                    .optional(Solicitor::getReference,
                        IS_APPLICANT2_REPRESENTED,
                        null,
                        "${labelContentApplicant2UC} solicitor's reference",
                        "The internal reference that the solicitor’s firm uses to identify the case")

                    .optional(Solicitor::getPhone,
                        IS_APPLICANT2_REPRESENTED,
                null,
                "${labelContentApplicant2UC} solicitor's phone number",
                "The solicitor’s direct phone number")

                    .mandatory(Solicitor::getEmail,
                        IS_APPLICANT2_REPRESENTED,
                        null,
                        "${labelContentApplicant2UC} solicitor’s email address",
                        "The solicitor’s direct email address")

                    .mandatory(Solicitor::getAddress,
                        IS_APPLICANT2_REPRESENTED,
                        null,
                        "${labelContentApplicant2UC} solicitor's postal address",
                        "solicitor’s postal address")

                    .mandatory(Solicitor::getAddressOverseas,
                        IS_APPLICANT2_REPRESENTED,
                            null,
                            "Is ${labelContentApplicant2UC} solicitor's postal address international?",
                            "Is solicitor's postal address international?")

                    .complex(Solicitor::getOrganisationPolicy, IS_APPLICANT2_REPRESENTED)
                        .complex(OrganisationPolicy::getOrganisation)
                            .mandatory(Organisation::getOrganisationId)
                            .done()
                        .optional(OrganisationPolicy::getOrgPolicyCaseAssignedRole, NEVER_SHOW, APPLICANT_2_SOLICITOR)
                        .optional(OrganisationPolicy::getOrgPolicyReference, NEVER_SHOW)
                        .done()
                    .done()

                .label("respondents-service-details-heading",
                    "# ${labelContentApplicant2UC} service details",
                    "applicant2SolicitorRepresented=\"No\"")

                .label("respondents-service-details-text1",
                    "It is important that you provide the respondent’s email address, if known, so that the court can serve documents to them digitally. "
                        + "If an email address is not provided, documents may need to be served by post, which can take longer.",
                    IS_RESPONDENT_NOT_REPRESENTED)

                .label("respondents-service-details-text2",
                    "You should also provide the respondent’s postal address. If their current address is not known, you may provide their last known address. "
                        + "If you are unable to provide a current or last known postal address, you can still submit the divorce application. However, you may need to "
                        + "make a separate application to the court to ask for permission to proceed with service in a different way. ",
                    IS_RESPONDENT_NOT_REPRESENTED)

                .label("respondents-service-details-text3",
                    "If you need to make any separate applications relating to service, these can be submitted after the divorce application has been submitted. "
                        + "You can do this using the ‘general application’ event.", // <-- Waiting for BA / Service to confirm this last line
                    IS_RESPONDENT_NOT_REPRESENTED)

                .optional(Applicant::getNonConfidentialEmail,
                    IS_APPLICANT2_REPRESENTED_OR_NOT_REPRESENTED,
                        null,
                        "${labelContentApplicant2UC} email address",
                        "Enter the email address which they actively use for personal emails. "
                            + "You should avoid using their work email address because it may not be private.")
                .optional(Applicant::getNonConfidentialAddress,
                    IS_APPLICANT2_REPRESENTED_OR_NOT_REPRESENTED,
                     null,
                     "${labelContentApplicant2UC} postal address",
                     "This address will be used to notify them about the application")
                .optionalWithoutDefaultValue(Applicant::getAddressOverseas,
                    IS_APPLICANT2_REPRESENTED_OR_NOT_REPRESENTED,
                    "Is ${labelContentApplicant2UC} postal address international?")
            .done();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(CaseDetails<CaseData, State> details,
                                                                  CaseDetails<CaseData, State> detailsBefore) {
        CaseData caseData = details.getData();
        Applicant applicant2 = caseData.getApplicant2();
        List<String> validationErrors = new ArrayList<>();

        boolean validApplicantEmail;
        if (isNotEmpty(applicant2.getNonConfidentialEmail())) {
            validApplicantEmail = EmailValidator.getInstance().isValid(applicant2.getNonConfidentialEmail());
            if (!validApplicantEmail) {
                validationErrors.add(INVALID_APPLICANT_EMAIL_ERROR);
            }
        }

        if (applicant2.isRepresented()) {
            boolean validSolicitorEmail = EmailValidator.getInstance().isValid(applicant2.getSolicitor().getEmail());
            if (!validSolicitorEmail) {
                validationErrors.add(INVALID_SOLICITOR_EMAIL_ERROR);
            }
        }

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .errors(validationErrors)
            .build();
    }
}
