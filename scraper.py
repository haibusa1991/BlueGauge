#!/usr/bin/env python3
import logging
from pathlib import Path
import requests
import sys

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
log = logging.getLogger(__name__)


class MoewClient:
    """
    Tries to download all daily bulletins since 01.01.2020 up to end of 2025. Generates folders for each year and month.
    Usage: scraper.py /home/user/moew
    If no directory is given, uses current directory.
    """
    BASE_URL = "https://moew.government.bg/static/media/ups/tiny/Daily%20Bulletin"

    def download_file(self, day: str, month: str, year: str) -> bytes:
        filename = f"{day}{month}{year}_Bulletin_Daily.pdf"
        url = f"{self.BASE_URL}/{filename}"
        log.debug(f"Downloading {url}")
        response = requests.get(url, timeout=10)
        if response.status_code == 200:
            return response.content
        else:
            raise Exception(f"Failed to download {filename} (HTTP {response.status_code})")


class Downloader:
    def __init__(self, moew_client: MoewClient, base_directory: str):
        self.moew_client = moew_client
        self.base_directory = Path(base_directory).resolve()
        self.base_directory.mkdir(parents=True, exist_ok=True)

    def download_file(self):
        for year in range(2020, 2026):
            current_year = self.base_directory / str(year)
            current_year.mkdir(exist_ok=True)

            for month in range(1, 13):
                month_str = f"{month:02d}"
                month_dir = current_year / month_str
                month_dir.mkdir(exist_ok=True)

                for day in range(1, 32):
                    day_str = f"{day:02d}"
                    try:
                        bytes_data = self.moew_client.download_file(day_str, month_str, str(year))
                        if bytes_data:
                            filename = f"{day_str}{month_str}{year}_Bulletin_Daily.pdf"
                            file_path = month_dir / filename
                            with open(file_path, "wb") as f:
                                f.write(bytes_data)
                            log.info(f"Downloaded file: {file_path}")
                        else:
                            log.warning(f"No data for {day_str}-{month_str}-{year}")

                    except Exception as e:
                        log.error(f"Error downloading {day_str}-{month_str}-{year}: {e}")


def main():
    # Get target directory from processor line, default to current directory
    target_dir = sys.argv[1] if len(sys.argv) > 1 else "."
    log.info(f"Using target directory: {target_dir}")

    moew_client = MoewClient()
    downloader = Downloader(moew_client, target_dir)
    downloader.download_file()


if __name__ == "__main__":
    main()

