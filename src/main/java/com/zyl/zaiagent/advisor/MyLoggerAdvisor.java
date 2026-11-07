package com.zyl.zaiagent.advisor;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.chat.model.MessageAggregator;
import reactor.core.publisher.Flux;


/**
 * 日志拦截器
 * 打印info日志，记录请求和响应
 */

@Slf4j
public class MyLoggerAdvisor implements CallAroundAdvisor, StreamAroundAdvisor {

	private static final Logger logger = LoggerFactory.getLogger(MyLoggerAdvisor.class);

	@Override
	public String getName() {
		return this.getClass().getSimpleName();
	}

	@Override
	public int getOrder() {
		return 0;
	}

	@Override
	public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
		logRequest(advisedRequest);

		AdvisedResponse advisedResponse = chain.nextAroundCall(advisedRequest);

		logResponse(advisedResponse);

		return advisedResponse;
	}

	@Override
	public Flux<AdvisedResponse> aroundStream(AdvisedRequest advisedRequest, StreamAroundAdvisorChain chain){
		logRequest(advisedRequest);

		Flux<AdvisedResponse> chatClientResponses = chain.nextAroundStream(advisedRequest);

		return (new MessageAggregator()).aggregateAdvisedResponse(chatClientResponses, this::logResponse);
	}

	private void logRequest(AdvisedRequest request) {
		logger.info("request: {}", request);
	}

	private void logResponse(AdvisedResponse advisedResponse) {
		logger.info("response: {}", advisedResponse);
	}

}