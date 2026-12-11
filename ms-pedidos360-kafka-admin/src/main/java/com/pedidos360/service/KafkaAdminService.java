package com.pedidos360.service;

import com.pedidos360.dto.TopicRequest;
import com.pedidos360.dto.TopicUpdateRequest;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.CreateTopicsResult;
import org.apache.kafka.clients.admin.DescribeTopicsResult;
import org.apache.kafka.clients.admin.ListConsumerGroupsResult;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.config.ConfigResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Service
public class KafkaAdminService {

    private static final Logger log = LoggerFactory.getLogger(KafkaAdminService.class);
    private static final long TIMEOUT_SEC = 20;

    private final AdminClient adminClient;

    public KafkaAdminService(AdminClient adminClient) {
        this.adminClient = adminClient;
    }

    public List<Map<String, Object>> listTopics() {
        try {
            Set<String> names = adminClient.listTopics().names().get(TIMEOUT_SEC, TimeUnit.SECONDS);
            if (names.isEmpty()) {
                return List.of();
            }
            DescribeTopicsResult described = adminClient.describeTopics(names);
            Map<String, TopicDescription> all = described.allTopicNames().get(TIMEOUT_SEC, TimeUnit.SECONDS);
            List<Map<String, Object>> result = new ArrayList<>();
            for (TopicDescription td : all.values()) {
                result.add(toTopicMap(td));
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Listado de topicos interrumpido", e);
        } catch (ExecutionException | TimeoutException e) {
            log.error("Error listando topicos: {}", e.getMessage(), e);
            throw new IllegalStateException("No se pudieron listar topicos: " + e.getMessage(), e);
        }
    }

    public Map<String, Object> createTopic(TopicRequest request) {
        if (!StringUtils.hasText(request.getName())) {
            throw new IllegalArgumentException("Nombre de topico vacio");
        }
        Map<String, String> configs = new HashMap<>(request.getConfigs());
        configs.putIfAbsent("retention.ms", "604800000");
        configs.putIfAbsent("cleanup.policy", "delete");

        NewTopic topic = new NewTopic(
                request.getName(),
                request.getPartitions(),
                request.getReplicationFactor().shortValue()
        );
        topic.configs(configs);

        try {
            CreateTopicsResult result = adminClient.createTopics(List.of(topic));
            result.all().get(TIMEOUT_SEC, TimeUnit.SECONDS);
            log.info("Topico creado name={} partitions={} rf={}",
                    request.getName(), request.getPartitions(), request.getReplicationFactor());
            Map<String, Object> body = new HashMap<>();
            body.put("name", request.getName());
            body.put("partitions", request.getPartitions());
            body.put("replicationFactor", request.getReplicationFactor());
            body.put("configs", configs);
            return body;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Creacion de topico interrumpida", e);
        } catch (ExecutionException | TimeoutException e) {
            log.error("Error creando topico {}: {}", request.getName(), e.getMessage(), e);
            throw new IllegalStateException("No se pudo crear el topico: " + e.getMessage(), e);
        }
    }

    public Map<String, Object> updateTopic(String name, TopicUpdateRequest request) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Nombre de topico vacio");
        }
        try {
            if (request.getPartitions() != null) {
                adminClient.createPartitions(Map.of(name, NewPartitions.increaseTo(request.getPartitions())))
                        .all()
                        .get(TIMEOUT_SEC, TimeUnit.SECONDS);
                log.info("Particiones de {} aumentadas a {}", name, request.getPartitions());
            }
            if (request.getConfigs() != null && !request.getConfigs().isEmpty()) {
                ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
                Collection<AlterConfigOp> ops = request.getConfigs().entrySet().stream()
                        .map(e -> new AlterConfigOp(new ConfigEntry(e.getKey(), e.getValue()), AlterConfigOp.OpType.SET))
                        .collect(Collectors.toList());
                adminClient.incrementalAlterConfigs(Map.of(resource, ops))
                        .all()
                        .get(TIMEOUT_SEC, TimeUnit.SECONDS);
                log.info("Configs actualizadas en {}: {}", name, request.getConfigs());
            }
            TopicDescription td = adminClient.describeTopics(List.of(name))
                    .allTopicNames()
                    .get(TIMEOUT_SEC, TimeUnit.SECONDS)
                    .get(name);
            return toTopicMap(td);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Actualizacion de topico interrumpida", e);
        } catch (ExecutionException | TimeoutException e) {
            log.error("Error actualizando topico {}: {}", name, e.getMessage(), e);
            throw new IllegalStateException("No se pudo actualizar el topico: " + e.getMessage(), e);
        }
    }

    public void deleteTopic(String name) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Nombre de topico vacio");
        }
        try {
            adminClient.deleteTopics(List.of(name)).all().get(TIMEOUT_SEC, TimeUnit.SECONDS);
            log.info("Topico eliminado: {}", name);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Eliminacion de topico interrumpida", e);
        } catch (ExecutionException | TimeoutException e) {
            log.error("Error eliminando topico {}: {}", name, e.getMessage(), e);
            throw new IllegalStateException("No se pudo eliminar el topico: " + e.getMessage(), e);
        }
    }

    public Map<String, Object> describeTopic(String name) {
        try {
            TopicDescription td = adminClient.describeTopics(List.of(name))
                    .allTopicNames()
                    .get(TIMEOUT_SEC, TimeUnit.SECONDS)
                    .get(name);
            Map<String, Object> map = toTopicMap(td);
            ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
            Config config = adminClient.describeConfigs(List.of(resource))
                    .all()
                    .get(TIMEOUT_SEC, TimeUnit.SECONDS)
                    .get(resource);
            Map<String, String> interesting = new HashMap<>();
            for (ConfigEntry entry : config.entries()) {
                if ("retention.ms".equals(entry.name())
                        || "cleanup.policy".equals(entry.name())
                        || "min.insync.replicas".equals(entry.name())) {
                    interesting.put(entry.name(), entry.value());
                }
            }
            map.put("configs", interesting);
            return map;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Describe interrumpido", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalArgumentException("Topico no encontrado o error: " + name, e);
        }
    }

    public List<Map<String, Object>> listConsumerGroups() {
        try {
            ListConsumerGroupsResult listed = adminClient.listConsumerGroups();
            return listed.all().get(TIMEOUT_SEC, TimeUnit.SECONDS).stream()
                    .map(g -> {
                        Map<String, Object> row = new HashMap<>();
                        row.put("groupId", g.groupId());
                        row.put("state", g.state().orElse(null));
                        row.put("type", g.type() != null ? g.type().toString() : null);
                        return row;
                    })
                    .collect(Collectors.toList());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Listado de consumer groups interrumpido", e);
        } catch (ExecutionException | TimeoutException e) {
            log.error("Error listando consumer groups: {}", e.getMessage(), e);
            throw new IllegalStateException("No se pudieron listar consumer groups: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> toTopicMap(TopicDescription td) {
        Map<String, Object> map = new HashMap<>();
        map.put("name", td.name());
        map.put("partitions", td.partitions().size());
        map.put("replicationFactor", td.partitions().isEmpty()
                ? 0
                : td.partitions().get(0).replicas().size());
        map.put("internal", td.isInternal());
        List<Map<String, Object>> parts = td.partitions().stream().map(p -> {
            Map<String, Object> pm = new HashMap<>();
            pm.put("partition", p.partition());
            pm.put("leader", p.leader() != null ? p.leader().id() : null);
            pm.put("replicas", p.replicas().stream().map(n -> n.id()).toList());
            pm.put("isr", p.isr().stream().map(n -> n.id()).toList());
            return pm;
        }).toList();
        map.put("partitionDetails", parts);
        return map;
    }
}
