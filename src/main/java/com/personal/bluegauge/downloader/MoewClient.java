package com.personal.bluegauge.downloader;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

//https://www.moew.government.bg/static/media/ups/tiny/Daily%20Bulletin/04052020_Bulletin_Daily.pdf
@FeignClient(name = "mosv-downloader", url="https://moew.government.bg/static/media/ups/tiny/Daily%20Bulletin")
public interface MoewClient {

    @GetMapping("/{day}{month}{year}_Bulletin_Daily.pdf")
    byte[] downloadFile(@PathVariable("day") String day,
                        @PathVariable("month") String month,
                        @PathVariable("year") String year);
}
