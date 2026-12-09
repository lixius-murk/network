package network.repo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import network.entity.NetworkEntity;
import network.entity.NodeEntity;
import network.utils.Format;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;



//data access layer component
@Repository
public class NetworkRepo {
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .enable(SerializationFeature.INDENT_OUTPUT);

    //in Double we have null as inf
    //immutable, so we use record
    public record NodeDto(int id, Double capacity, Double x, Double y) {
    }

    public record LinkDto(int from, int to, Double capacity) {
    }

    public record NetworkDto(boolean fullDuplex, List<NodeDto> nodes, List<LinkDto> links) {
    }

    public void save(NetworkEntity network, File file) throws IOException {
        List<NodeDto> nodes = network.getNodes().stream()
                .map(n -> new NodeDto(n.getId(), finite(n.getCapacity()), finite(n.getX()), finite(n.getY())))
                .toList();
        List<LinkDto> links = network.getLinks().stream()
                .map(l -> new LinkDto(l.getFrom(), l.getTo(), finite(l.getCapacity())))
                .toList();
        mapper.writeValue(file, new NetworkDto(network.isFullDuplex(), nodes, links));
    }

    public NetworkEntity load(File file) throws IOException {
        NetworkDto dto;
        try {
            dto = mapper.readValue(file, NetworkDto.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Некорректный JSON: " + e.getOriginalMessage());
        }
        if (dto.nodes() == null || dto.links() == null) {
            throw new IllegalArgumentException("Некорректная структура JSON: ожидается 'узел узел [ёмкость];'");
        }
        NetworkEntity network = new NetworkEntity();
        network.setFullDuplex(dto.fullDuplex());
        for (NodeDto item : dto.nodes()) {
            NodeEntity node = new NodeEntity(item.id(), infinite(item.capacity()));
            if (item.x() != null && item.y() != null) {
                node.setX(item.x());
                node.setY(item.y());
            }
            network.addNode(node);
        }
        for (LinkDto item : dto.links()) {
            network.addLink(item.from(), item.to(), infinite(item.capacity()));
        }
        return network;
    }

    // "x y [capacity]", separators: space, comma, semicolon, tab;
    public NetworkEntity importEdges(File file) throws IOException {
        NetworkEntity network = new NetworkEntity();
        for (String line : Files.readAllLines(file.toPath())) {
            String text = line.trim();
            if (text.isEmpty() || text.startsWith("//")) {
                continue;
            }
            String[] parts = text.split(",;");
            try {
                if (parts.length < 2) {
                    throw new NumberFormatException();
                }
                int from = Integer.parseInt(parts[0]);
                int to = Integer.parseInt(parts[1]);
                double capacity = parts.length > 2 ? Format.capacity(parts[2]) : 1;
                for (int id : new int[]{from, to}) {
                    if (network.getNode(id) == null) {
                        network.addNode(new NodeEntity(id, Double.POSITIVE_INFINITY));
                    }
                }
                network.addLink(from, to, capacity);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Ожидается 'узел узел [ёмкость];': " + text);
            }
        }
        return network;
    }

    private Double finite(double value) {
        return Double.isFinite(value) ? value : null;
    }

    private double infinite(Double value) {
        return value == null ? Double.POSITIVE_INFINITY : value;
    }

}