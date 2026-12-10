package cloud.cholewa.shelly.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The status of one component of a Gen2+ device - the body of the MQTT topic
 * {@code <device id>/status/<component>:<id>} and the answer of {@code <Component>.GetStatus}.
 * The samples of the cover, the light, the rgb, the presence zone and the illuminance have the
 * shape read from the devices of the house (firmware 1.7.5 and 2.0.1); the Bluetooth
 * components follow the documentation of Shelly - no device of the house has one paired yet.
 */
class Gen2StatusDecodeTest {

    @Test
    void shouldDecodeACoverAtRest() {
        CoverStatus cover = Samples.decode("gen2/cover-status.json", CoverStatus.class);

        assertEquals(0, cover.getId());
        assertEquals("limit_switch", cover.getSource());
        assertEquals("open", cover.getState());
        assertEquals(0.0, cover.getApower());
        assertEquals(232.4, cover.getVoltage());
        assertEquals(0.0, cover.getCurrent());
        assertEquals(0.0, cover.getPf());
        assertEquals(50.0, cover.getFreq());
        assertEquals(668.733, cover.getAenergy().getTotal());
        assertEquals(List.of(0.0, 0.0, 0.0), cover.getAenergy().getByMinute());
        assertEquals(1791888840L, cover.getAenergy().getMinuteTs());
        assertEquals(40.4, cover.getTemperature().gettC());
        assertEquals(104.7, cover.getTemperature().gettF());
        assertTrue(cover.getPosControl());
        assertEquals("open", cover.getLastDirection());
        assertEquals(100, cover.getCurrentPos());
        // sent only on the way to a position
        assertNull(cover.getTargetPos());
        assertTrue(cover.getErrors().isEmpty());
    }

    @Test
    void shouldDecodeACoverOnItsWayToAPosition() {
        CoverStatus cover = Samples.decode("gen2/cover-status-moving.json", CoverStatus.class);

        assertEquals("closing", cover.getState());
        assertEquals("HTTP_in", cover.getSource());
        assertEquals("close", cover.getLastDirection());
        assertEquals(74, cover.getCurrentPos());
        assertEquals(30, cover.getTargetPos());
        assertEquals(118.6, cover.getApower());
    }

    // The switch of a device with a meter: the measurements have fractions, which the older
    // ShellyPro4StatusResponse of this library cuts off.
    @Test
    void shouldDecodeASwitchWithItsMeasurements() {
        SwitchStatus output = Samples.decode("gen2/switch-status.json", SwitchStatus.class);

        assertEquals(2, output.getId());
        assertEquals("init", output.getSource());
        assertTrue(output.getOutput());
        assertEquals(41.3, output.getApower());
        assertEquals(231.2, output.getVoltage());
        assertEquals(0.184, output.getCurrent());
        assertEquals(0.97, output.getPf());
        assertEquals(50.0, output.getFreq());
        assertEquals(5123.45, output.getAenergy().getTotal());
        assertEquals(39.1, output.getTemperature().gettC());
        assertTrue(output.getErrors().isEmpty());
        assertNull(output.getTimerStartedAt());
        assertNull(output.getTimerDuration());
    }

    // No timer runs: the device leaves both fields out, and they stay unset (2.9.0, HAS-595)
    @Test
    void shouldLeaveTheTimerOfASwitchUnsetWhenNoneRuns() {
        SwitchStatus output = Samples.decodeText("{}", SwitchStatus.class);

        assertNull(output.getTimerStartedAt());
        assertNull(output.getTimerDuration());
    }

    // A timer of the output runs (toggle_after of Switch.Set): when it started, in Unix seconds
    // with a fraction, and how long it is (2.9.0, HAS-595)
    @Test
    void shouldDecodeTheTimerOfASwitch() {
        SwitchStatus output = Samples.decode("gen2/switch-status-timer.json", SwitchStatus.class);

        assertTrue(output.getOutput());
        assertEquals(1791889200.42, output.getTimerStartedAt());
        assertEquals(8100.0, output.getTimerDuration());
    }

    @Test
    void shouldDecodeADimmerWithAChangeUnderWay() {
        Gen2LightStatus light = Samples.decode("gen2/light-status.json", Gen2LightStatus.class);

        assertEquals(0, light.getId());
        assertEquals("HTTP_in", light.getSource());
        assertTrue(light.getOutput());
        assertEquals(80, light.getBrightness());
        assertTrue(light.getTransition().getTarget().getOutput());
        assertEquals(20, light.getTransition().getTarget().getBrightness());
        assertEquals(1791888931.42, light.getTransition().getStartedAt());
        assertEquals(3.0, light.getTransition().getDuration());
        assertEquals(37.0, light.getTemperature().gettC());
        assertEquals(1688.578, light.getAenergy().getTotal());
        assertEquals(7.2, light.getApower());
        assertEquals(0.031, light.getCurrent());
        assertEquals(228.0, light.getVoltage());
    }

    @Test
    void shouldDecodeAnRgbLight() {
        RgbwStatus rgb = Samples.decode("gen2/rgb-status.json", RgbwStatus.class);

        assertEquals("SHC", rgb.getSource());
        assertTrue(rgb.getOutput());
        assertEquals(List.of(255, 120, 0), rgb.getRgb());
        assertEquals(100, rgb.getBrightness());
        // the profile rgb has no white channel
        assertNull(rgb.getWhite());
        assertNull(rgb.getTransition());
        assertEquals(11.4, rgb.getApower());
        assertEquals(12.1, rgb.getVoltage());
    }

    @Test
    void shouldDecodeAnRgbwLight() {
        RgbwStatus rgbw = Samples.decode("gen2/rgbw-status.json", RgbwStatus.class);

        assertEquals("init", rgbw.getSource());
        assertFalse(rgbw.getOutput());
        assertEquals(List.of(0, 0, 255), rgbw.getRgb());
        assertEquals(128, rgbw.getWhite());
        assertEquals(40, rgbw.getBrightness());
    }

    @Test
    void shouldDecodeAPresenceZone() {
        PresenceStatus zone = Samples.decode("gen2/presencezone-status.json", PresenceStatus.class);

        assertEquals(200, zone.getId());
        assertTrue(zone.getValue());
        assertEquals(2, zone.getNumObjects());
    }

    // A Presence Gen4 sends the word alone.
    @Test
    void shouldDecodeAnIlluminanceWithoutLux() {
        IlluminanceStatus illuminance = Samples.decode("gen2/illuminance-status.json", IlluminanceStatus.class);

        assertEquals(0, illuminance.getId());
        assertEquals("bright", illuminance.getIllumination());
        assertNull(illuminance.getLux());
    }

    @Test
    void shouldDecodeWhatABatteryThermometerPublishes() {
        TemperatureStatus temperature = Samples.decode("gen2/temperature-status.json", TemperatureStatus.class);
        assertEquals(21.4, temperature.gettC());
        assertEquals(70.5, temperature.gettF());

        HumidityStatus humidity = Samples.decode("gen2/humidity-status.json", HumidityStatus.class);
        assertEquals(48.2, humidity.getRh());

        DevicePowerStatus power = Samples.decode("gen2/devicepower-status.json", DevicePowerStatus.class);
        assertEquals(5.47, power.getBattery().getV());
        assertEquals(76, power.getBattery().getPercent());
        assertFalse(power.getExternal().getPresent());
    }

    @Test
    void shouldDecodeABluetoothDevice() {
        BthomeDeviceStatus device = Samples.decode("gen2/bthomedevice-status.json", BthomeDeviceStatus.class);

        assertEquals(200, device.getId());
        assertEquals(-68, device.getRssi());
        assertEquals(100, device.getBattery());
        assertEquals(41, device.getPacketId());
        assertEquals(1791888700L, device.getLastUpdatedTs());
    }

    // The value of a Bluetooth sensor has the type of what it measures: the model keeps it as
    // Jackson reads it - a Boolean for a window, and for a number whatever the JSON spelled:
    // a Double with a fraction, an Integer without one. A reader takes it as a Number.
    @Test
    void shouldKeepTheValueOfABluetoothSensorInItsOwnType() {
        BthomeSensorStatus temperature =
            Samples.decode("gen2/bthomesensor-status-number.json", BthomeSensorStatus.class);
        assertEquals(201, temperature.getId());
        assertEquals(21.6, temperature.getValue());
        assertEquals(1791888700L, temperature.getLastUpdatedTs());

        BthomeSensorStatus window = Samples.decode("gen2/bthomesensor-status-boolean.json", BthomeSensorStatus.class);
        assertEquals(Boolean.TRUE, window.getValue());

        BthomeSensorStatus whole = Samples.decodeText("{\"id\":201,\"value\":21}", BthomeSensorStatus.class);
        assertEquals(21, whole.getValue());
        assertEquals(21.0, assertInstanceOf(Number.class, whole.getValue()).doubleValue());
    }

    @Test
    void shouldDecodeTheConfigurationOfABluetoothSensor() {
        BthomeSensorConfig config = Samples.decode("gen2/bthomesensor-config.json", BthomeSensorConfig.class);

        assertEquals(201, config.getId());
        assertEquals("00:00:5e:00:53:01", config.getAddr());
        assertEquals(69, config.getObjId());
        assertEquals(0, config.getIdx());
        assertEquals("Outside temperature", config.getName());
    }

    @Test
    void shouldDecodeTheConfigurationOfABluetoothDevice() {
        BthomeDeviceConfig config = Samples.decode("gen2/bthomedevice-config.json", BthomeDeviceConfig.class);

        assertEquals(200, config.getId());
        assertEquals("00:00:5e:00:53:02", config.getAddr());
        assertEquals("Weather station", config.getName());
    }

    // the shape a Pro 3EM (2.1.0, the profile triphase) answered at the grid entry (HAS-327), the
    // values invented: phase a returns energy to the grid, so its active power and the total are
    // negative; the neutral current is null on a meter without its sensor, no error is sent
    @Test
    void shouldDecodeTheReadingsOfAThreePhaseMeter() {
        EmStatus meter = Samples.decode("gen2/em-status.json", EmStatus.class);

        assertEquals(0, meter.getId());
        assertEquals(236.8, meter.getaVoltage());
        assertEquals(1.652, meter.getaCurrent());
        assertEquals(-171.4, meter.getaActPower());
        assertEquals(391.2, meter.getaAprtPower());
        assertEquals(0.44, meter.getaPf());
        assertEquals(50.0, meter.getaFreq());
        assertEquals(31.2, meter.getbActPower());
        assertEquals(26.7, meter.getcActPower());
        assertEquals(49.9, meter.getcFreq());
        assertNull(meter.getnCurrent());
        assertEquals(6.001, meter.getTotalCurrent());
        assertEquals(-113.5, meter.getTotalActPower());
        assertEquals(1413.0, meter.getTotalAprtPower());
        assertTrue(meter.getErrors().isEmpty());
        assertTrue(meter.getaErrors().isEmpty());
    }

    // what the documentation of the Pro 3EM says a meter sends with a fault: the errors of a phase
    // and of the meter, as words - a list of strings, never an enum
    @Test
    void shouldDecodeTheErrorsOfAThreePhaseMeter() {
        EmStatus meter = Samples.decode("gen2/em-status-errors.json", EmStatus.class);

        assertEquals(List.of("out_of_range:voltage"), meter.getaErrors());
        assertTrue(meter.getbErrors().isEmpty());
        assertEquals(List.of("phase_sequence"), meter.getErrors());
    }

    // the energy counters in Wh, taken and returned per phase and in total
    @Test
    void shouldDecodeTheEnergyCountersOfAThreePhaseMeter() {
        EmDataStatus counters = Samples.decode("gen2/emdata-status.json", EmDataStatus.class);

        assertEquals(0, counters.getId());
        assertEquals(243011.25, counters.getaTotalActEnergy());
        assertEquals(732540.5, counters.getaTotalActRetEnergy());
        assertEquals(398140.0, counters.getbTotalActEnergy());
        assertEquals(694090.75, counters.getbTotalActRetEnergy());
        assertEquals(249860.5, counters.getcTotalActEnergy());
        assertEquals(732220.25, counters.getcTotalActRetEnergy());
        assertEquals(891011.75, counters.getTotalAct());
        assertEquals(2158851.5, counters.getTotalActRet());
    }

    // the shape a PM Mini Gen3 (2.1.1) answered (HAS-389), the values invented: a meter without a
    // relay - no output, no temperature, no power factor; the energy in Wh, the minutes in mWh
    @Test
    void shouldDecodeTheReadingsOfAPowerMeter() {
        Pm1Status meter = Samples.decode("gen2/pm1-status.json", Pm1Status.class);

        assertEquals(0, meter.getId());
        assertEquals(231.6, meter.getVoltage());
        assertEquals(2.874, meter.getCurrent());
        assertEquals(612.4, meter.getApower());
        assertEquals(50.0, meter.getFreq());
        assertEquals(48210.512, meter.getAenergy().getTotal());
        assertEquals(List.of(10206.465, 10188.102, 10197.330), meter.getAenergy().getByMinute());
        assertEquals(1791888840L, meter.getAenergy().getMinuteTs());
        assertEquals(0.0, meter.getRetAenergy().getTotal());
        assertTrue(meter.getErrors().isEmpty());
    }

    // the shape a Plug S Gen3 (2.1.0) answered with a weather station paired (HAS-236): the status
    // and the config of every dynamic component as raw maps, the attrs left out
    @Test
    void shouldDecodeAPageOfTheComponents() {
        ShellyComponentsPage page = Samples.decode("rpc/components-page-1.json", ShellyComponentsPage.class);

        assertEquals(0, page.getOffset());
        assertEquals(3, page.getTotal());
        assertEquals(27, page.getCfgRev());
        assertEquals(2, page.getComponents().size());
        ShellyComponent sensor = page.getComponents().get(1);
        assertEquals("bthomesensor:200", sensor.getKey());
        assertEquals(1, sensor.getConfig().get("obj_id"));
        assertEquals("00:00:5e:00:53:02", sensor.getConfig().get("addr"));
        assertEquals(100, sensor.getStatus().get("value"));
    }

    // "Not sent" has to stay apart from "off" and from zero: nothing has a default.
    // The virtual components of a Shelly X device (HAS-315): the shape of the water valve, an XT1 on
    // firmware 2.0.1 - no id in a status, the value of an object an open map
    @Test
    void shouldDecodeTheVirtualComponentsOfAShellyX() {
        NumberStatus flow = Samples.decode("gen2/number-status.json", NumberStatus.class);
        assertEquals(0.012, flow.getValue());
        assertEquals("sys", flow.getSource());
        assertEquals(1700000400L, flow.getLastUpdateTs());

        BooleanStatus state = Samples.decode("gen2/boolean-status.json", BooleanStatus.class);
        assertTrue(state.getValue());
        assertEquals(1700000100L, state.getLastUpdateTs());

        ObjectStatus counter = Samples.decode("gen2/object-status.json", ObjectStatus.class);
        assertEquals(1700000520L, counter.getLastUpdateTs());
        Map<?, ?> values = assertInstanceOf(Map.class, counter.getValue().get("counter"));
        assertEquals(12.345678901, values.get("total"));
        assertEquals(1700000460, values.get("minute_ts"));
        assertEquals(List.of(4.5, 12, 0), values.get("by_minute"));
    }

    // a whole number of a number arrives as a double all the same
    @Test
    void shouldReadAWholeNumberOfANumberAsADouble() {
        assertEquals(0.0, Samples.decodeText("{\"value\":0}", NumberStatus.class).getValue());
    }

    // what Shelly.GetComponents says of a component beside its status and config - the owner and
    // the role of a virtual one, by which a service finds the reading it wants
    @Test
    void shouldKeepTheAttributesOfAComponent() {
        ShellyComponentsPage page = Samples.decode("rpc/components-virtual.json", ShellyComponentsPage.class);

        assertEquals(5, page.getTotal());
        ShellyComponent pressure = page.getComponents().get(2);
        assertEquals("number:201", pressure.getKey());
        assertEquals(Map.of("owner", "service:0", "role", "water_pressure"), pressure.getAttrs());
        assertEquals(312.5, pressure.getStatus().get("value"));
    }

    @Test
    void shouldLeaveWhatADeviceDoesNotSendUnset() {
        CoverStatus cover = Samples.decodeText("{}", CoverStatus.class);
        assertNull(cover.getState());
        assertNull(cover.getCurrentPos());
        assertNull(cover.getPosControl());

        Gen2LightStatus light = Samples.decodeText("{}", Gen2LightStatus.class);
        assertNull(light.getOutput());
        assertNull(light.getBrightness());

        RgbwStatus rgbw = Samples.decodeText("{}", RgbwStatus.class);
        assertNull(rgbw.getOutput());
        assertNull(rgbw.getWhite());

        PresenceStatus zone = Samples.decodeText("{}", PresenceStatus.class);
        assertNull(zone.getValue());
        assertNull(zone.getNumObjects());

        SwitchStatus output = Samples.decodeText("{}", SwitchStatus.class);
        assertNull(output.getOutput());
        assertNull(output.getApower());

        BthomeDeviceConfig device = Samples.decodeText("{}", BthomeDeviceConfig.class);
        assertNull(device.getId());
        assertNull(device.getAddr());

        ShellyComponentsPage page = Samples.decodeText("{}", ShellyComponentsPage.class);
        assertNull(page.getOffset());
        assertNull(page.getTotal());
        assertNull(page.getCfgRev());

        ShellyComponent component = Samples.decodeText("{}", ShellyComponent.class);
        assertNull(component.getKey());

        EmStatus meter = Samples.decodeText("{}", EmStatus.class);
        assertNull(meter.getaActPower());
        assertNull(meter.getTotalActPower());

        EmDataStatus counters = Samples.decodeText("{}", EmDataStatus.class);
        assertNull(counters.getTotalAct());
        assertNull(counters.getTotalActRet());

        Pm1Status powerMeter = Samples.decodeText("{}", Pm1Status.class);
        assertNull(powerMeter.getApower());
        assertNull(powerMeter.getAenergy());
        assertNull(powerMeter.getRetAenergy());
    }

    @Test
    void shouldLeaveWhatAVirtualComponentDoesNotSendUnset() {
        NumberStatus number = Samples.decodeText("{}", NumberStatus.class);
        assertNull(number.getValue());
        assertNull(number.getSource());
        assertNull(number.getLastUpdateTs());

        BooleanStatus state = Samples.decodeText("{}", BooleanStatus.class);
        assertNull(state.getValue());
        assertNull(state.getLastUpdateTs());

        assertNull(Samples.decodeText("{}", ObjectStatus.class).getLastUpdateTs());
    }

    // The one exception: a list. The generator starts it empty, so a list a device did not
    // send cannot be told from one it sent empty - ask isEmpty(), never get(0).
    @Test
    void shouldReadAListADeviceDoesNotSendAsEmpty() {
        assertTrue(Samples.decodeText("{}", RgbwStatus.class).getRgb().isEmpty());
        assertTrue(Samples.decodeText("{}", CoverStatus.class).getErrors().isEmpty());
        assertTrue(Samples.decodeText("{}", EnergyCounter.class).getByMinute().isEmpty());
        assertTrue(Samples.decodeText("{}", ShellyComponentsPage.class).getComponents().isEmpty());
        // ...and a map: a component listed without its status or config reads as an empty one
        assertTrue(Samples.decodeText("{}", ShellyComponent.class).getStatus().isEmpty());
        assertTrue(Samples.decodeText("{}", ShellyComponent.class).getConfig().isEmpty());
        assertTrue(Samples.decodeText("{}", ShellyComponent.class).getAttrs().isEmpty());
        assertTrue(Samples.decodeText("{}", ObjectStatus.class).getValue().isEmpty());
    }

    // ...and only for a model that was decoded or made with new: the builder leaves a list it
    // was not given null. A stub built for a test has to give every list its code reads.
    @Test
    void shouldLeaveAListTheBuilderWasNotGivenNull() {
        assertNull(RgbwStatus.builder().build().getRgb());
        assertNull(CoverStatus.builder().build().getErrors());
        assertTrue(new RgbwStatus().getRgb().isEmpty());
    }
}
