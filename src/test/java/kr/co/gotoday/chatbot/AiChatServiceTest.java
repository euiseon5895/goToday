package kr.co.gotoday.chatbot;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AiChatServiceTest {

    private AiChatService createStubService(final String ollamaReply, final String ragReply) {
        return new AiChatService() {
            @Override
            String callOllama(String prompt) {
                return ollamaReply;
            }

            @Override
            String callRagService(String userMsg) {
                return ragReply;
            }
        };
    }

    @Test
    void routesCancelIntentToMypageGuide() {
        AiChatService svc = createStubService("CMD:LINK_GUIDE", null);
        String res = svc.processUserRequest("예약 취소하고 싶어", 1);
        assertTrue(res.contains("/mypage/main"));
    }

    @Test
    void routesOtherIntentToRagServiceWhenAvailable() {
        AiChatService svc = createStubService("CMD:OTHER", "[D-Day 차등 환불] 관람일 8일 전 이상은 100% 환불됩니다.");
        String res = svc.processUserRequest("5일 전 취소하면 몇 퍼센트 환불돼?", 1);
        assertTrue(res.contains("100% 환불"));
    }

    @Test
    void fallsBackToInquiryWhenRagServiceIsUnavailable() {
        AiChatService svc = createStubService("CMD:OTHER", null);
        String res = svc.processUserRequest("기타 문의", 1);
        assertTrue(res.contains("/mypage/reply_list"));
    }
}
