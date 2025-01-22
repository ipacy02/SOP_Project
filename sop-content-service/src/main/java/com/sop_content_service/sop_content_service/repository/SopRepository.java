package com.sop_content_service.sop_content_service.repository;

import com.sop_content_service.sop_content_service.enums.Visibility;
import com.sop_content_service.sop_content_service.model.Sop;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.UUID;

public interface SopRepository extends MongoRepository<Sop, String> {
    List<Sop> findAllByOrderByCreatedAtDesc();
    boolean existsById(String id);
    @Query(value = "{ '$or': [ " +
            "    { '$and': [ " +
            "        { 'status': 'PUBLISHED' }, " +
            "        { '$or': [ " +
            "            { 'departmentId': ?0 }, " +
            "            { '$and': [ " +
            "                { 'departmentId': { '$ne': ?0 } }, " +
            "                { 'visibility': 'PUBLIC' } " +
            "            ]} " +
            "        ]} " +
            "    ]}, " +
            "    { '$or': [ " +
            "        { 'authorId': ?1 }, " +
            "        { 'approverId': ?1 }, " +
            "        { 'reviewers': ?1 } " +
            "    ]} " +
            "] }",
            sort = "{ 'createdAt': -1 }")
    List<Sop> findAccessibleSops(UUID departmentId, UUID userId);

    @Query(value = "{ '$or': [ " +
            "    { 'departmentId': ?0 }, " +
            "    { '$and': [ " +
            "        { 'departmentId': { '$ne': ?0 } }, " +
            "        { 'status': 'PUBLISHED' }, " +
            "        { 'visibility': 'PUBLIC' } " +
            "    ]} " +
            "] }",
            sort = "{ 'createdAt': -1 }")
    List<Sop> findDepartmentSops(UUID departmentId);
}
