package com.personal.bluegauge.external;

import java.net.URI;
import java.time.LocalDate;

public interface MoewUriBuilder {

	URI buildUrl(LocalDate date);
}
