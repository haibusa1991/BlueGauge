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
    WATER_BULLETIN_BASE_URL = "https://www.moew.government.bg/static/media/ups/tiny/Water%20Daily%20Bulletin"

    def download_file(self, day: str, month: str, year: str) -> tuple[str, bytes]:
        failures = []
        for extension in ("pdf", "doc"):
            filename = f"{day}{month}{year}_Bulletin_Daily.{extension}"
            for base_url in (self.BASE_URL, self.WATER_BULLETIN_BASE_URL):
                url = f"{base_url}/{filename}"
                log.debug(f"Downloading {url}")
                try:
                    response = requests.get(url, timeout=10)
                except requests.exceptions.RequestException as error:
                    failures.append(f"{url} ({error})")
                    continue

                if response.status_code != 200:
                    failures.append(f"{url} (HTTP {response.status_code})")
                elif not response.content:
                    failures.append(f"{url} (empty response)")
                else:
                    return filename, response.content

        raise RuntimeError(f"Failed to download {', '.join(failures)}")


class Downloader:
    def __init__(self, moew_client: MoewClient, base_directory: str):
        self.moew_client = moew_client
        self.base_directory = Path(base_directory).resolve()
        self.base_directory.mkdir(parents=True, exist_ok=True)

    def download_file(self):
        for year in range(2020, 2027):
            current_year = self.base_directory / str(year)
            current_year.mkdir(exist_ok=True)

            for month in range(1, 13):
                month_str = f"{month:02d}"
                month_dir = current_year / month_str
                month_dir.mkdir(exist_ok=True)

                for day in range(1, 32):
                    day_str = f"{day:02d}"
                    try:
                        filename, bytes_data = self.moew_client.download_file(
                            day_str, month_str, str(year)
                        )
                        file_path = month_dir / filename
                        file_path.write_bytes(bytes_data)
                        log.info(f"Downloaded file: {file_path}")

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

