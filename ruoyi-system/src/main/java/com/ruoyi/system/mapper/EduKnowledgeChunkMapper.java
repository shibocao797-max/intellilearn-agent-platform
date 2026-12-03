package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.EduKnowledgeChunk;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Educational knowledge chunk Data layer
 *
 * @author edu-agent
 */
public interface EduKnowledgeChunkMapper
{
    /**
     * Query knowledge chunks
     *
     * @param chunk Query conditions
     * @return Knowledge chunks
     */
    public List<EduKnowledgeChunk> selectKnowledgeChunkList(EduKnowledgeChunk chunk);

    /**
     * Retrieve knowledge chunks by keyword
     *
     * @param keywords Keywords
     * @param limit Retrieval count
     * @return Knowledge chunks
     */
    public List<EduKnowledgeChunk> searchKnowledgeChunks(@Param("keywords") List<String> keywords,
                                                         @Param("limit") Integer limit);

    /**
     * Query enabled knowledge slices, for local vectors Similarity Rearrange.
     *
     * @param limit Maximum number of candidates
     * @return Knowledge chunks
     */
    public List<EduKnowledgeChunk> selectEnabledKnowledgeChunks(@Param("limit") Integer limit);

    /**
     * Insert a knowledge chunk
     *
     * @param chunk Knowledge chunk
     * @return Results
     */
    public int insertKnowledgeChunk(EduKnowledgeChunk chunk);
}
