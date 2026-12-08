from backend.drivers.domain.device_details import DeviceDetails
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.usage import Usage


class DriverDetails(Driver):
    devices: list[DeviceDetails]
    usage: Usage
