package com.a406.ddib.payment.global.docs.config;

public class ErrorCodeDocs {
	public static final String MARKDOWN = """
		### Payment Error Codes
		|코드|메시지|HTTP|
		|---|---|---|
		|P4005|결제 취소가 불가능한 상태입니다.|409|
		|P5021|결제 취소에 실패했습니다.|502|
		""";
}
