package com.pedidos360.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.HashMap;
import java.util.Map;

public class TopicRequest {

    @NotBlank
    private String name;

    @NotNull
    @Min(1)
    @Max(32)
    private Integer partitions = 3;

    @NotNull
    @Min(1)
    @Max(3)
    private Integer replicationFactor = 3;

    /** retention.ms, cleanup.policy, etc. */
    private Map<String, String> configs = new HashMap<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getPartitions() {
        return partitions;
    }

    public void setPartitions(Integer partitions) {
        this.partitions = partitions;
    }

    public Integer getReplicationFactor() {
        return replicationFactor;
    }

    public void setReplicationFactor(Integer replicationFactor) {
        this.replicationFactor = replicationFactor;
    }

    public Map<String, String> getConfigs() {
        return configs;
    }

    public void setConfigs(Map<String, String> configs) {
        this.configs = configs != null ? configs : new HashMap<>();
    }
}
