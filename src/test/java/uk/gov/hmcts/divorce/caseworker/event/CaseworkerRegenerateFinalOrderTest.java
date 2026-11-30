package uk.gov.hmcts.divorce.caseworker.event;

import com.google.common.collect.Lists;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.divorce.divorcecase.model.CaseData;
import uk.gov.hmcts.divorce.divorcecase.model.CaseDocuments;
import uk.gov.hmcts.divorce.divorcecase.model.FinalOrder;
import uk.gov.hmcts.divorce.divorcecase.model.State;
import uk.gov.hmcts.divorce.divorcecase.model.UserRole;
import uk.gov.hmcts.divorce.document.DocumentGenerator;
import uk.gov.hmcts.divorce.document.model.DivorceDocument;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static uk.gov.hmcts.divorce.caseworker.event.CaseworkerRegenerateFinalOrder.CASEWORKER_REGENERATE_FINAL_ORDER;
import static uk.gov.hmcts.divorce.document.DocumentConstants.FINAL_ORDER_TEMPLATE_ID;
import static uk.gov.hmcts.divorce.document.DocumentConstants.REGENERATED_FINAL_ORDER_DOCUMENT_NAME;
import static uk.gov.hmcts.divorce.document.model.DocumentType.FINAL_ORDER_GRANTED;
import static uk.gov.hmcts.divorce.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.divorce.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.divorce.testutil.TestConstants.TEST_CASE_ID;

@ExtendWith(MockitoExtension.class)
class CaseworkerRegenerateFinalOrderTest {

    @Mock
    private DocumentGenerator documentGenerator;

    @InjectMocks
    private CaseworkerRegenerateFinalOrder caseworkerRegenerateFinalOrder;

    @Test
    void shouldAddConfigurationToConfigBuilder() {
        final ConfigBuilderImpl<CaseData, State, UserRole> configBuilder = createCaseDataConfigBuilder();

        caseworkerRegenerateFinalOrder.configure(configBuilder);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getId)
            .contains(CASEWORKER_REGENERATE_FINAL_ORDER);
    }

    @Test
    void shouldNotRegenerateCourtOrdersForDigitalCaseWhenThereAreNoExistingCOEAndCOGrantedAndFOGrantedDocumentsForDigitalCase() {
        final CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();

        final CaseData caseData = CaseData.builder().documents(CaseDocuments.builder()
            .documentsGenerated(Lists.newArrayList())

            .build())
            .finalOrder(FinalOrder.builder().applicant1CanIntendToSwitchToSoleFo(YesOrNo.YES).build()).build();

        caseDetails.setId(TEST_CASE_ID);
        caseDetails.setData(caseData);

        doAnswer(invocation -> {
            CaseData regeneratedCaseData = invocation.getArgument(3);
            regeneratedCaseData.setDocuments(CaseDocuments.builder()
                .documentsGenerated(Lists.newArrayList(
                    ListValue.<DivorceDocument>builder()
                        .id("1")
                        .value(DivorceDocument.builder()
                            .documentType(FINAL_ORDER_GRANTED)
                            .build())
                        .build()
                ))
                .build());
            return null;
        }).when(documentGenerator).generateAndStoreCaseDocument(
            eq(FINAL_ORDER_GRANTED),
            eq(FINAL_ORDER_TEMPLATE_ID),
            eq(REGENERATED_FINAL_ORDER_DOCUMENT_NAME),
            any(CaseData.class),
            eq(caseDetails.getId())
        );

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            caseworkerRegenerateFinalOrder.aboutToSubmit(caseDetails, caseDetails);

        verify(documentGenerator).generateAndStoreCaseDocument(eq(FINAL_ORDER_GRANTED),
            eq(FINAL_ORDER_TEMPLATE_ID),
            eq(REGENERATED_FINAL_ORDER_DOCUMENT_NAME),
            any(),
            anyLong());
    }
}
