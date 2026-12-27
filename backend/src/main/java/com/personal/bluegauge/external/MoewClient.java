package com.personal.bluegauge.external;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.net.URI;

@FeignClient(name = "moew", url = "https://www.moew.government.bg")
public interface MoewClient {

	@GetMapping
	byte[] getBulletin(URI url);
}
