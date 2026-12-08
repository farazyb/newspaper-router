from backend.drivers.domain.driver import Driver
from backend.drivers.domain.joined_device import JoinedDevice
from backend.drivers.domain.usage import Usage


class DriverOverview(Driver):
    devices: list[JoinedDevice]
    usage: Usage
